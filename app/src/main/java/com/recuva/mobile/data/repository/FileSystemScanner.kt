package com.recuva.mobile.data.repository

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import com.recuva.mobile.domain.model.FileCategory
import com.recuva.mobile.domain.model.RecoverableFile
import com.recuva.mobile.domain.model.RecoverySource
import com.recuva.mobile.domain.usecase.ConfidenceEvaluator
import com.recuva.mobile.domain.usecase.FileClassifier
import com.recuva.mobile.domain.usecase.FileIds
import com.recuva.mobile.domain.usecase.MagicBytes
import java.io.File

/**
 * Walks shared storage looking for well-known trash / recycle folders, Android ".trashed-" files and
 * LOST.DIR fragments. Read-only. Needs All-files access on Android 11+.
 */
class FileSystemScanner(private val ctx: Context) {

    fun hasAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager() else true

    private val trashDirs = setOf(".trash", ".trashbin", ".trashed", ".recycle", "recycle", ".recyclebin", "\$recycle.bin", ".bin")
    private val orphanDirs = setOf("lost.dir")

    private data class Node(val dir: File, val trash: Boolean, val orphan: Boolean)

    @Suppress("DEPRECATION")
    private fun roots(): List<File> {
        val set = LinkedHashSet<File>()
        set += Environment.getExternalStorageDirectory()
        ctx.getExternalFilesDirs(null).filterNotNull().forEach { d ->
            val p = d.absolutePath
            val i = p.indexOf("/Android/")
            if (i > 0) set += File(p.substring(0, i))
        }
        return set.filter { it.exists() && it.canRead() }
    }

    suspend fun scan(ctl: ScanController, onFile: (RecoverableFile) -> Unit) {
        for (root in roots()) {
            val stack = ArrayDeque<Node>()
            stack.addLast(Node(root, false, false))
            while (stack.isNotEmpty()) {
                ctl.checkpoint()
                val node = stack.removeLast()
                val children = node.dir.listFiles() ?: continue
                for (child in children) {
                    if (child.isDirectory) {
                        // App-private data is not reachable on modern Android and only slows the walk.
                        if (child.name == "Android" && node.dir == root) continue
                        val lname = child.name.lowercase()
                        stack.addLast(Node(child, node.trash || lname in trashDirs, node.orphan || lname in orphanDirs))
                    } else if (child.isFile) {
                        val trashed = child.name.startsWith(".trashed-")
                        if ((node.trash || node.orphan || trashed) && child.name != ".nomedia") {
                            onFile(build(child, node.orphan))
                        }
                    }
                }
            }
        }
    }

    private fun build(file: File, orphan: Boolean): RecoverableFile {
        val name = FileClassifier.displayNameOf(file.name)
        val ext = FileClassifier.extensionOf(name)
        val mime = FileClassifier.mimeFor(ext)
        val uri = Uri.fromFile(file)
        val header = FileProbe.readHeader(ctx, uri)
        val sig = header?.let { MagicBytes.matches(ext, it) }
        val source = if (orphan) RecoverySource.ORPHAN_FRAGMENT else RecoverySource.TRASH_FOLDER
        val a = ConfidenceEvaluator.evaluate(source, file.length(), header != null, sig)
        val base = RecoverableFile(
            id = FileIds.make(source, uri.toString()), name = name, extension = ext, uri = uri.toString(),
            originalPath = null, foundAt = file.absolutePath, mimeType = mime, sizeBytes = file.length(),
            category = FileClassifier.categoryOf(name, mime), source = source,
            confidence = a.confidence, evidence = a.evidence,
            modifiedAtMs = file.lastModified().takeIf { it > 0 }, expiresAtMs = null
        )
        return if (base.category == FileCategory.OTHER || base.category == FileCategory.ARCHIVE ||
            base.category == FileCategory.DOCUMENT || base.confidence == com.recuva.mobile.domain.model.Confidence.NOT_RECOVERABLE
        ) base else MetadataExtractor.enrich(ctx, base)
    }
}
