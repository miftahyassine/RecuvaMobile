package com.recuva.mobile.utils

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import com.recuva.mobile.domain.usecase.PermissionPlanner

object PermissionChecker {
    fun mediaPermissions(): Array<String> = PermissionPlanner.requiredMediaPermissions(Build.VERSION.SDK_INT).toTypedArray()

    fun hasMedia(ctx: Context): Boolean =
        mediaPermissions().all { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }

    fun hasAllFiles(ctx: Context): Boolean =
        if (PermissionPlanner.needsAllFilesAccess(Build.VERSION.SDK_INT)) Environment.isExternalStorageManager() else hasMedia(ctx)

    fun hasNotifications(ctx: Context): Boolean =
        !PermissionPlanner.needsNotificationPermission(Build.VERSION.SDK_INT) ||
            ContextCompat.checkSelfPermission(ctx, "android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED
}
