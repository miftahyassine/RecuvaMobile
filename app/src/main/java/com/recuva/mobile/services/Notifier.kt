package com.recuva.mobile.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.recuva.mobile.R
import com.recuva.mobile.utils.PermissionChecker

object Notifier {
    private const val CHANNEL = "restore_results"

    fun restoreFinished(ctx: Context, ok: Int, failed: Int) {
        if (!PermissionChecker.hasNotifications(ctx)) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Restore results", NotificationManager.IMPORTANCE_DEFAULT))
        val title = if (failed == 0) "Restore complete" else "Restore finished with issues"
        val text = "$ok restored" + if (failed > 0) ", $failed failed" else ""
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_recover)
            .setContentTitle(title).setContentText(text).setAutoCancel(true).build()
        try {
            NotificationManagerCompat.from(ctx).notify(1001, n)
        } catch (_: SecurityException) {
        }
    }
}
