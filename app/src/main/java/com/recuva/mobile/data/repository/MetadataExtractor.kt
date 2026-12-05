package com.recuva.mobile.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.recuva.mobile.domain.model.FileCategory
import com.recuva.mobile.domain.model.RecoverableFile

/** Fills in dimensions / duration from the file itself when the scan source did not supply them. */
object MetadataExtractor {
    fun enrich(ctx: Context, f: RecoverableFile): RecoverableFile {
        if (f.uri.startsWith("root:")) return f
        val uri = Uri.parse(f.uri)
        return try {
            when (f.category) {
                FileCategory.PHOTO -> {
                    if (f.width != null) f else {
                        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
                        if (o.outWidth > 0) f.copy(width = o.outWidth, height = o.outHeight) else f
                    }
                }
                FileCategory.VIDEO, FileCategory.AUDIO -> {
                    if (f.durationMs != null && (f.category == FileCategory.AUDIO || f.width != null)) f else {
                        val r = MediaMetadataRetriever()
                        try {
                            r.setDataSource(ctx, uri)
                            val d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                            val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                            val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                            f.copy(durationMs = f.durationMs ?: d, width = f.width ?: w, height = f.height ?: h)
                        } finally {
                            r.release()
                        }
                    }
                }
                else -> f
            }
        } catch (e: Exception) {
            f
        }
    }
}
