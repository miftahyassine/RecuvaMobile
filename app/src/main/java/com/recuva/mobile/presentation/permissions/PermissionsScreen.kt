package com.recuva.mobile.presentation.permissions

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.recuva.mobile.domain.usecase.PermissionPlanner
import com.recuva.mobile.presentation.components.AppCard
import com.recuva.mobile.presentation.components.GradientButton
import com.recuva.mobile.presentation.components.ScreenHeader
import com.recuva.mobile.presentation.theme.Brand
import com.recuva.mobile.utils.PermissionChecker

@Composable
fun PermissionsScreen(onContinue: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val media = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    // `tick` is read so this recomputes after returning from system dialogs/settings.
    val hasMedia = tick.let { PermissionChecker.hasMedia(ctx) }
    val hasAll = tick.let { PermissionChecker.hasAllFiles(ctx) }
    val hasNotif = tick.let { PermissionChecker.hasNotifications(ctx) }
    val sdk = Build.VERSION.SDK_INT

    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader("Permissions")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Only what is needed, and only for the reason shown.", color = MaterialTheme.colorScheme.onSurfaceVariant)

            PermCard(
                "Photos, videos & audio", hasMedia, required = true,
                why = "Lets the app list items Android has moved to its trash and read them so you can preview and restore them.",
                action = if (hasMedia) null else "Grant access" to { media.launch(PermissionChecker.mediaPermissions()) }
            )
            if (PermissionPlanner.needsAllFilesAccess(sdk)) {
                PermCard(
                    "All files access", hasAll, required = false,
                    why = "Optional. Needed only to look inside trash/recycle folders of other apps and to find documents/archives. Skip it if you only need photos, videos and audio.",
                    action = if (hasAll) null else "Open settings" to {
                        val i = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                        runCatching { ctx.startActivity(i) }.onFailure { ctx.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
                        Unit
                    }
                )
            }
            if (PermissionPlanner.needsNotificationPermission(sdk)) {
                PermCard(
                    "Notifications", hasNotif, required = false,
                    why = "Optional. Shows a notification when a restore finishes.",
                    action = if (hasNotif) null else "Allow" to { notif.launch("android.permission.POST_NOTIFICATIONS") }
                )
            }
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Destination folder", style = MaterialTheme.typography.titleMedium)
                    Text("No permission is requested up front. When you restore, you pick a folder with Android's system folder picker and the app can write only there.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Root (advanced, optional)", style = MaterialTheme.typography.titleMedium)
                    Text("Never requested automatically. If your device is rooted you can enable it in Settings. Root lets the app read trash locations that Android hides; it does not enable raw undelete.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Column(Modifier.padding(20.dp)) {
            GradientButton(if (hasMedia) "Continue" else "Continue without media access", modifier = Modifier.fillMaxWidth(), onClick = onContinue)
        }
    }
}

@Composable
private fun PermCard(title: String, granted: Boolean, required: Boolean, why: String, action: Pair<String, () -> Unit>?) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (granted) Icon(Icons.Rounded.CheckCircle, "Granted", tint = Brand.good)
                else Text(if (required) "Required" else "Optional", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(why, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (action != null) OutlinedButton(onClick = action.second, modifier = Modifier.fillMaxWidth()) { Text(action.first) }
        }
    }
}
