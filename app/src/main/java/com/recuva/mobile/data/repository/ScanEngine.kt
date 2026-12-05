package com.recuva.mobile.data.repository

import android.content.Context
import com.recuva.mobile.domain.model.RecoverableFile
import com.recuva.mobile.domain.model.ScanOptions
import com.recuva.mobile.domain.usecase.PermissionPlanner
import com.recuva.mobile.utils.PermissionChecker
import android.os.Build

/** Runs every enabled recovery source in sequence. Returns human-readable notes about skipped sources. */
class ScanEngine(private val ctx: Context) {

    suspend fun scan(
        opts: ScanOptions,
        ctl: ScanController,
        onStage: (label: String, index: Int, total: Int) -> Unit,
        onFile: (RecoverableFile) -> Unit
    ): List<String> {
        val notes = ArrayList<String>()
        val seen = HashSet<String>()
        fun emit(f: RecoverableFile) {
            if (seen.add("${f.name.lowercase()}|${f.sizeBytes}")) onFile(f)
        }

        val total = 1 + (if (opts.includeFolders) 1 else 0) + (if (opts.includeRoot) 1 else 0)
        var step = 0

        onStage("Android trash (MediaStore)", ++step, total)
        if (!PermissionPlanner.supportsMediaStoreTrash(Build.VERSION.SDK_INT)) {
            notes += "MediaStore trash needs Android 11 or newer; it was skipped on this device."
        } else if (!PermissionChecker.hasMedia(ctx)) {
            notes += "Media permission is missing, so the Android trash could not be queried."
        } else {
            MediaStoreTrashScanner(ctx).scan(ctl) { emit(it) }
        }

        if (opts.includeFolders) {
            onStage("Trash & recycle folders", ++step, total)
            val fs = FileSystemScanner(ctx)
            if (!fs.hasAccess()) {
                notes += "Folder scan skipped: All-files access is not granted (optional permission)."
            } else {
                fs.scan(ctl) { emit(it) }
            }
        }

        if (opts.includeRoot) {
            onStage("Root scan (advanced)", ++step, total)
            if (!RootShell.isAvailable()) {
                notes += "Root scan skipped: root access is not available or was denied."
            } else {
                RootScanner().scan(ctl) { emit(it) }
            }
        }
        return notes
    }
}
