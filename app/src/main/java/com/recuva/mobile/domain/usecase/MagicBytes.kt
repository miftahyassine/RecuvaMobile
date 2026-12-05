package com.recuva.mobile.domain.usecase

/** File-signature checks: real evidence that a file's content matches its extension. */
object MagicBytes {
    private fun starts(h: ByteArray, off: Int, vararg v: Int): Boolean {
        if (h.size < off + v.size) return false
        for (i in v.indices) if ((h[off + i].toInt() and 0xFF) != v[i]) return false
        return true
    }

    private fun ascii(h: ByteArray, off: Int, s: String) = starts(h, off, *s.map { it.code }.toIntArray())

    /** @return true = matches, false = mismatch, null = no signature known for this extension. */
    fun matches(ext: String, header: ByteArray): Boolean? = when (ext.lowercase()) {
        "jpg", "jpeg" -> starts(header, 0, 0xFF, 0xD8, 0xFF)
        "png" -> starts(header, 0, 0x89, 0x50, 0x4E, 0x47)
        "gif" -> ascii(header, 0, "GIF8")
        "webp" -> ascii(header, 0, "RIFF") && ascii(header, 8, "WEBP")
        "wav" -> ascii(header, 0, "RIFF") && ascii(header, 8, "WAVE")
        "avi" -> ascii(header, 0, "RIFF") && ascii(header, 8, "AVI ")
        "pdf" -> ascii(header, 0, "%PDF")
        "zip", "docx", "xlsx", "pptx" -> starts(header, 0, 0x50, 0x4B, 0x03, 0x04)
        "doc", "xls", "ppt" -> starts(header, 0, 0xD0, 0xCF, 0x11, 0xE0)
        "rar" -> ascii(header, 0, "Rar!")
        "7z" -> starts(header, 0, 0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C)
        "mkv", "webm" -> starts(header, 0, 0x1A, 0x45, 0xDF, 0xA3)
        "flac" -> ascii(header, 0, "fLaC")
        "mp3" -> ascii(header, 0, "ID3") ||
            (header.size >= 2 && (header[0].toInt() and 0xFF) == 0xFF && (header[1].toInt() and 0xE0) == 0xE0)
        "mp4", "mov", "m4a", "heic", "heif", "3gp" -> ascii(header, 4, "ftyp")
        "txt" -> header.isNotEmpty() && header.none { it.toInt() == 0 }
        else -> null
    }
}
