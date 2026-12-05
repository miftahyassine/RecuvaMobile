package com.recuva.mobile.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import com.recuva.mobile.domain.model.FileCategory
import com.recuva.mobile.domain.model.RecoverableFile

object Thumbnails {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun decodeSampled(ctx: Context, uri: Uri, target: Int): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0) return null
        var s = 1
        while (o.outWidth / (s * 2) >= target && o.outHeight / (s * 2) >= target) s *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = s }
        return ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
    }

    fun load(ctx: Context, f: RecoverableFile, target: Int = 256): Bitmap? {
        if (f.uri.startsWith("root:")) return null
        cache.get(f.id)?.let { return it }
        val uri = Uri.parse(f.uri)
        val bmp = try {
            when (f.category) {
                FileCategory.PHOTO -> decodeSampled(ctx, uri, target)
                FileCategory.VIDEO -> {
                    val r = MediaMetadataRetriever()
                    try {
                        r.setDataSource(ctx, uri)
                        r.getFrameAtTime(0)
                    } finally {
                        r.release()
                    }
                }
                else -> null
            }
        } catch (e: Exception) {
            null
        }
        if (bmp != null) cache.put(f.id, bmp)
        return bmp
    }
}
