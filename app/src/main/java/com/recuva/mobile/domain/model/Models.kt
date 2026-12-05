package com.recuva.mobile.domain.model

enum class FileCategory(val label: String) {
    PHOTO("Photos"), VIDEO("Videos"), AUDIO("Audio"),
    DOCUMENT("Documents"), ARCHIVE("Archives"), OTHER("Other")
}

enum class Confidence(val label: String, val shortLabel: String) {
    HIGH("High confidence", "High"),
    MEDIUM("Medium confidence", "Medium"),
    LOW("Low confidence", "Low"),
    NOT_RECOVERABLE("Not recoverable", "None")
}

enum class RecoverySource(val label: String) {
    MEDIASTORE_TRASH("Android trash (MediaStore)"),
    TRASH_FOLDER("Trash / recycle folder"),
    ORPHAN_FRAGMENT("Orphaned fragment (LOST.DIR)"),
    ROOT_ACCESS("Root scan")
}

enum class ThemeMode { DARK, LIGHT, SYSTEM }

/** A single item found by the scanner. Only items with real detection evidence are ever created. */
data class RecoverableFile(
    val id: String,
    val name: String,
    val extension: String,
    val uri: String,
    /** Original location, only when Android recorded it (MediaStore RELATIVE_PATH). */
    val originalPath: String?,
    /** Where the item currently sits on disk, when known. */
    val foundAt: String?,
    val mimeType: String,
    val sizeBytes: Long,
    val category: FileCategory,
    val source: RecoverySource,
    val confidence: Confidence,
    val evidence: String,
    val modifiedAtMs: Long?,
    /** When Android will permanently purge a trashed item. NOT the deletion date. */
    val expiresAtMs: Long?,
    val width: Int? = null,
    val height: Int? = null,
    val durationMs: Long? = null
)

data class ScanOptions(val includeFolders: Boolean, val includeRoot: Boolean)

data class ScanRecord(
    val timestampMs: Long,
    val durationMs: Long,
    val total: Int,
    val perCategory: Map<String, Int>,
    val cancelled: Boolean
)

data class RestoreOutcome(
    val fileName: String,
    val savedAs: String?,
    val success: Boolean,
    val message: String,
    val bytes: Long
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val scanFolders: Boolean = true,
    val scanRoot: Boolean = false,
    val onboarded: Boolean = false
)

data class StorageInfo(val totalBytes: Long, val freeBytes: Long) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0)
    val usedFraction: Float get() = if (totalBytes <= 0) 0f else (usedBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
}
