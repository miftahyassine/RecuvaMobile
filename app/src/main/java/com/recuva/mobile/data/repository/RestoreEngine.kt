package com.recuva.mobile.data.repository

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.recuva.mobile.domain.model.RecoverableFile
import com.recuva.mobile.domain.model.RestoreOutcome
import com.recuva.mobile.domain.usecase.UniqueNameGenerator
import java.io.IOException
import java.io.OutputStream

/** Copies selected items into a user-chosen folder (Storage Access Framework). Never touches the source. */
class RestoreEngine(private val ctx: Context) {

    fun restore(
        files: List<RecoverableFile>,
        tree: Uri,
        onProgress: (done: Int, current: String) -> Unit
    ): List<RestoreOutcome> {
        val dir = DocumentFile.fromTreeUri(ctx, tree)
        if (dir == null || !dir.isDirectory || !dir.canWrite()) {
            return files.map { RestoreOutcome(it.name, null, false, "Destination folder is not writable.", 0) }
        }
        val existing = dir.listFiles().mapNotNull { it.name }.toMutableSet()
        val out = ArrayList<RestoreOutcome>()
        files.forEachIndexed { i, f ->
            onProgress(i, f.name)
            out += restoreOne(f, dir, existing)
        }
        onProgress(files.size, "")
        return out
    }

    private fun restoreOne(f: RecoverableFile, dir: DocumentFile, existing: MutableSet<String>): RestoreOutcome {
        val target = UniqueNameGenerator.unique(UniqueNameGenerator.sanitize(f.name), existing)
        var created: DocumentFile? = null
        return try {
            val doc = dir.createFile(f.mimeType, target)
                ?: return RestoreOutcome(f.name, null, false, "Could not create the destination file.", 0)
            created = doc
            val written = ctx.contentResolver.openOutputStream(doc.uri, "w")?.use { copy(f, it) }
                ?: throw IOException("Could not open the destination for writing.")
            if (written <= 0L) throw IOException("No data could be read from the source.")
            val finalName = doc.name ?: target
            existing += finalName
            val note = if (f.sizeBytes > 0 && written != f.sizeBytes) "Restored (size differs from index: $written bytes)." else "Restored."
            RestoreOutcome(f.name, finalName, true, note, written)
        } catch (e: Exception) {
            runCatching { created?.delete() }
            RestoreOutcome(f.name, null, false, e.message ?: e.javaClass.simpleName, 0)
        }
    }

    private fun copy(f: RecoverableFile, out: OutputStream): Long {
        if (f.uri.startsWith("root:")) return RootShell.copyTo(f.uri.removePrefix("root:"), out)
        val input = ctx.contentResolver.openInputStream(Uri.parse(f.uri)) ?: throw IOException("Source is no longer available.")
        return input.use { it.copyTo(out) }
    }
}
