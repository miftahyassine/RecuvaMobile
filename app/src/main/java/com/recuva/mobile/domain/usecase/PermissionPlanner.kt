package com.recuva.mobile.domain.usecase

/** Pure logic describing which permissions each Android version needs (unit-testable). */
object PermissionPlanner {
    fun requiredMediaPermissions(sdk: Int): List<String> =
        if (sdk >= 33) listOf(
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.READ_MEDIA_AUDIO"
        ) else listOf("android.permission.READ_EXTERNAL_STORAGE")

    /** MediaStore.IS_TRASHED / MATCH_ONLY exist from Android 11 (API 30). */
    fun supportsMediaStoreTrash(sdk: Int): Boolean = sdk >= 30

    /** Reading other apps' trash folders on disk needs All-files access from Android 11. */
    fun needsAllFilesAccess(sdk: Int): Boolean = sdk >= 30

    fun needsNotificationPermission(sdk: Int): Boolean = sdk >= 33
}
