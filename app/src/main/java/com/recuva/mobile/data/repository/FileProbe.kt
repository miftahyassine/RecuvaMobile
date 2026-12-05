package com.recuva.mobile.data.repository

import android.content.Context
import android.net.Uri

object FileProbe {
    /** Reads up to [n] leading bytes. Returns null if the content cannot be opened. */
    fun readHeader(ctx: Context, uri: Uri, n: Int = 16): ByteArray? = try {
        ctx.contentResolver.openInputStream(uri)?.use { s ->
            val buf = ByteArray(n)
            var read = 0
            while (read < n) {
                val r = s.read(buf, read, n - read)
                if (r < 0) break
                read += r
            }
            buf.copyOf(read)
        }
    } catch (e: Exception) {
        null
    }
}
