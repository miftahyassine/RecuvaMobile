package com.recuva.mobile.data.repository

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import com.recuva.mobile.domain.model.RecoverableFile
import com.recuva.mobile.domain.model.RecoverySource
import com.recuva.mobile.domain.usecase.ConfidenceEvaluator
import com.recuva.mobile.domain.usecase.FileClassifier
import com.recuva.mobile.domain.usecase.FileIds
import com.recuva.mobile.domain.usecase.MagicBytes

/**
 * Lists items Android itself has moved to the trash (MediaStore.IS_TRASHED, Android 11+).
 * Only items the app is allowed to see are returned; nothing is modified.
 */
class MediaStoreTrashScanner(private val ctx: Context) {

    suspend fun scan(ctl: ScanController, onFile: (RecoverableFile) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val base = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.DATE_EXPIRES,
            MediaStore.MediaColumns.WIDTH,
            MediaStore.MediaColumns.HEIGHT,
            MediaStore.MediaColumns.DURATION,
            MediaStore.MediaColumns.RELATIVE_PATH
        )
        val args = Bundle().apply {
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
            putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(MediaStore.MediaColumns.DATE_MODIFIED))
            putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
        }
        ctx.contentResolver.query(base, projection, args, null)?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val iName = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val iMime = c.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val iSize = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val iMod = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            val iExp = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_EXPIRES)
            val iW = c.getColumnIndexOrThrow(MediaStore.MediaColumns.WIDTH)
            val iH = c.getColumnIndexOrThrow(MediaStore.MediaColumns.HEIGHT)
            val iDur = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DURATION)
            val iPath = c.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)

            while (c.moveToNext()) {
                ctl.checkpoint()
                val rawName = c.getString(iName) ?: continue
                val name = FileClassifier.displayNameOf(rawName)
                val mimeCol = c.getString(iMime)
                val ext = FileClassifier.extensionOf(name)
                val uri: Uri = MediaStore.setIncludeTrashed(ContentUris.withAppendedId(base, c.getLong(iId)))
                val size = c.getLong(iSize)
                val header = FileProbe.readHeader(ctx, uri)
                val sig = header?.let { MagicBytes.matches(ext, it) }
                val a = ConfidenceEvaluator.evaluate(RecoverySource.MEDIASTORE_TRASH, size, header != null, sig)
                val rel = c.getString(iPath)
                val mod = c.getLong(iMod)
                val exp = if (c.isNull(iExp)) 0L else c.getLong(iExp)
                val mime = mimeCol ?: FileClassifier.mimeFor(ext)
                onFile(
                    RecoverableFile(
                        id = FileIds.make(RecoverySource.MEDIASTORE_TRASH, uri.toString()),
                        name = name, extension = ext, uri = uri.toString(),
                        originalPath = rel?.let { it + name }, foundAt = null,
                        mimeType = mime, sizeBytes = size,
                        category = FileClassifier.categoryOf(name, mime),
                        source = RecoverySource.MEDIASTORE_TRASH,
                        confidence = a.confidence, evidence = a.evidence,
                        modifiedAtMs = if (mod > 0) mod * 1000 else null,
                        expiresAtMs = if (exp > 0) exp * 1000 else null,
                        width = c.getInt(iW).takeIf { it > 0 },
                        height = c.getInt(iH).takeIf { it > 0 },
                        durationMs = c.getLong(iDur).takeIf { it > 0 }
                    )
                )
            }
        }
    }
}
