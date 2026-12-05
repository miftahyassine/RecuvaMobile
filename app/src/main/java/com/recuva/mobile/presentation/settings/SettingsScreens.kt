@file:OptIn(ExperimentalMaterial3Api::class)

package com.recuva.mobile.presentation.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.recuva.mobile.domain.model.FileCategory
import com.recuva.mobile.domain.model.ThemeMode
import com.recuva.mobile.domain.usecase.Format
import com.recuva.mobile.presentation.MainViewModel
import com.recuva.mobile.presentation.components.AppCard
import com.recuva.mobile.presentation.components.EmptyState
import com.recuva.mobile.presentation.components.ScreenHeader
import com.recuva.mobile.presentation.components.SectionTitle

@Composable
fun HistoryScreen(vm: MainViewModel, onBack: () -> Unit) {
    val history by vm.history.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader("Scan history", onBack) {
            if (history.isNotEmpty()) TextButton(onClick = vm::clearHistory) { Text("Clear") }
        }
        if (history.isEmpty()) {
            EmptyState(Icons.Rounded.History, "No scans yet", "Completed scans appear here. Only counts are stored, never file contents.")
        } else {
            LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(history) { r ->
                    AppCard {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(Format.date(r.timestampMs), style = MaterialTheme.typography.titleMedium)
                            Text(
                                (if (r.cancelled) "Stopped early · " else "") + "${r.total} items · ${Format.duration(r.durationMs)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val parts = r.perCategory.entries.sortedBy { runCatching { FileCategory.valueOf(it.key).ordinal }.getOrDefault(99) }
                                .joinToString(" · ") { (k, v) -> "${runCatching { FileCategory.valueOf(k).label }.getOrDefault(k)}: $v" }
                            if (parts.isNotEmpty()) Text(parts, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit, onAbout: () -> Unit, onPermissions: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val root by vm.rootAvailable.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader("Settings", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Theme")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.values().forEach { m ->
                            FilterChip(selected = s.themeMode == m, onClick = { vm.setTheme(m) },
                                label = { Text(m.name.lowercase().replaceFirstChar { it.uppercase() }) })
                        }
                    }
                }
            }
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle("Scan sources")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Trash & recycle folders")
                            Text("Needs optional All-files access.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(s.scanFolders, vm::setScanFolders)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Root module (advanced)")
                            Text("Only for rooted devices. Reads trash locations Android hides; it does not carve raw storage.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(s.scanRoot, vm::setScanRoot)
                    }
                    OutlinedButton(onClick = vm::checkRoot, modifier = Modifier.fillMaxWidth()) {
                        Text(when (root) {
                            null -> "Check root access"
                            true -> "Root available ✓ (tap to re-check)"
                            false -> "Root not available (tap to re-check)"
                        })
                    }
                }
            }
            OutlinedButton(onClick = onPermissions, modifier = Modifier.fillMaxWidth()) { Text("Manage permissions") }
            OutlinedButton(onClick = onAbout, modifier = Modifier.fillMaxWidth()) { Text("About, privacy & recovery limitations") }
            Text("Recuva Mobile 1.0.0 · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader("About & limitations", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Block("What Recuva Mobile finds", listOf(
                "Files Android has moved to its trash (Android 11+), for the media types the app may read.",
                "Files sitting in trash / recycle folders, \".trashed-\" files and LOST.DIR fragments, when All-files access is granted.",
                "On rooted devices (optional): the same kinds of trash locations that scoped storage hides."
            ))
            Block("What it cannot do", listOf(
                "It cannot undelete files that were permanently deleted. On a non-rooted phone, Android's sandbox does not let apps read raw storage.",
                "Even with root, modern phones use encrypted, TRIM-enabled flash storage, so permanently deleted data is usually gone. This app does not claim otherwise.",
                "Other apps' private trash (for example some gallery apps' internal recycle bins) is not readable by any normal app.",
                "Android does not record when a file was deleted, so deletion dates are never shown. Original paths are shown only when Android kept them."
            ))
            Block("Confidence levels", listOf(
                "High: Android marks it trashed and the content opens correctly.",
                "Medium: found in a trash folder and the file header matches its extension.",
                "Low: found, but unverified, partial or with a mismatching header.",
                "Not recoverable: detected, but empty or unreadable."
            ))
            Block("Privacy", listOf(
                "Everything happens on your device. The app has no internet permission, no ads, no analytics and no cloud storage.",
                "Scanning is read-only. Restoring copies a file into a folder you choose and never overwrites existing files.",
                "Scan history stores only dates and counts."
            ))
        }
    }
}

@Composable
private fun Block(title: String, lines: List<String>) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(title)
            lines.forEach { Text("•  $it", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
