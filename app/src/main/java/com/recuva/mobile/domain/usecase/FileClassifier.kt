package com.recuva.mobile.domain.usecase

import com.recuva.mobile.domain.model.FileCategory

object FileClassifier {
    private val photo = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp")
    private val video = setOf("mp4", "mkv", "avi", "mov", "3gp", "webm")
    private val audio = setOf("mp3", "wav", "aac", "m4a", "flac", "ogg", "opus")
    private val document = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt")
    private val archive = setOf("zip", "rar", "7z", "tar", "gz")

    private val mimes = mapOf(
        "jpg" to "image/jpeg", "jpeg" to "image/jpeg", "png" to "image/png", "webp" to "image/webp",
        "gif" to "image/gif", "heic" to "image/heic", "heif" to "image/heif", "bmp" to "image/bmp",
        "mp4" to "video/mp4", "mkv" to "video/x-matroska", "avi" to "video/x-msvideo",
        "mov" to "video/quicktime", "3gp" to "video/3gpp", "webm" to "video/webm",
        "mp3" to "audio/mpeg", "wav" to "audio/wav", "aac" to "audio/aac", "m4a" to "audio/mp4",
        "flac" to "audio/flac", "ogg" to "audio/ogg", "opus" to "audio/opus",
        "pdf" to "application/pdf", "doc" to "application/msword",
        "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "xls" to "application/vnd.ms-excel",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "ppt" to "application/vnd.ms-powerpoint",
        "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "txt" to "text/plain", "rtf" to "application/rtf",
        "zip" to "application/zip", "rar" to "application/vnd.rar", "7z" to "application/x-7z-compressed"
    )

    private val trashPrefix = Regex("^\\.(trashed|pending)-\\d+-")

    fun extensionOf(name: String): String {
        val i = name.lastIndexOf('.')
        return if (i <= 0 || i == name.length - 1) "" else name.substring(i + 1).lowercase()
    }

    /** Android renames trashed files to ".trashed-<expiry>-<name>"; this returns the user-facing name. */
    fun displayNameOf(rawName: String): String {
        val stripped = rawName.replace(trashPrefix, "")
        return stripped.ifEmpty { rawName }
    }

    fun mimeFor(ext: String): String = mimes[ext.lowercase()] ?: "application/octet-stream"

    fun categoryOf(name: String, mime: String?): FileCategory {
        val ext = extensionOf(name)
        when {
            ext in photo -> return FileCategory.PHOTO
            ext in video -> return FileCategory.VIDEO
            ext in audio -> return FileCategory.AUDIO
            ext in document -> return FileCategory.DOCUMENT
            ext in archive -> return FileCategory.ARCHIVE
        }
        val m = mime?.lowercase().orEmpty()
        return when {
            m.startsWith("image/") -> FileCategory.PHOTO
            m.startsWith("video/") -> FileCategory.VIDEO
            m.startsWith("audio/") -> FileCategory.AUDIO
            m == "application/pdf" || m.startsWith("text/") || m.contains("officedocument") ||
                m == "application/msword" -> FileCategory.DOCUMENT
            m.contains("zip") || m.contains("rar") || m.contains("7z") -> FileCategory.ARCHIVE
            else -> FileCategory.OTHER
        }
    }
}
