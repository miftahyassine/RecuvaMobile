package com.recuva.mobile.presentation.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.recuva.mobile.domain.model.FileCategory
import com.recuva.mobile.domain.usecase.Format
import com.recuva.mobile.presentation.MainViewModel
import com.recuva.mobile.presentation.components.AppCard
import com.recuva.mobile.presentation.components.FileThumb
import com.recuva.mobile.presentation.components.GradientButton
import com.recuva.mobile.presentation.components.SectionTitle
import com.recuva.mobile.presentation.components.iconFor
import com.recuva.mobile.presentation.theme.Brand

@Composable
fun DashboardScreen(
    vm: MainViewModel,
    onScan: () -> Unit,
    onCategory: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit
) {
    val storage by vm.storage.collectAsStateWithLifecycle()
    val files by vm.files.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refreshStorage() }

    LazyColumn(
        Modifier.fillMaxSize().systemBarsPadding(),
        contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Brand.gradient), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.RestoreFromTrash, null, tint = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Welcome back", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Text("Recuva Mobile", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onHistory) { Icon(Icons.Rounded.History, "Scan history") }
                IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, "Settings") }
            }
        }
        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val track = MaterialTheme.colorScheme.surfaceVariant
                    Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val sw = 10.dp.toPx()
                            val s = Size(size.width - sw, size.height - sw)
                            drawArc(track, 0f, 360f, false, Offset(sw / 2, sw / 2), s, style = Stroke(sw))
                            drawArc(Brand.gradient, -90f, 360f * storage.usedFraction, false, Offset(sw / 2, sw / 2), s, style = Stroke(sw, cap = StrokeCap.Round))
                        }
                        Text("${(storage.usedFraction * 100).toInt()}%", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text("Device storage", style = MaterialTheme.typography.titleMedium)
                        Text("${Format.size(storage.usedBytes)} used of ${Format.size(storage.totalBytes)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${Format.size(storage.freeBytes)} free", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            GradientButton(
                if (scan.running) "Scan in progress…" else "Scan for recoverable files",
                Icons.Rounded.Search, Modifier.fillMaxWidth(), onClick = onScan
            )
        }
        item {
            SectionTitle("Quick access", Modifier.padding(bottom = 10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val tiles = listOf(
                    Triple("Photos", "PHOTO", FileCategory.PHOTO), Triple("Videos", "VIDEO", FileCategory.VIDEO),
                    Triple("Audio", "AUDIO", FileCategory.AUDIO), Triple("Documents", "DOCUMENT", FileCategory.DOCUMENT),
                    Triple("Other", "OTHER", FileCategory.OTHER)
                )
                items(tiles) { (label, tab, cat) ->
                    val n = files.count { if (cat == FileCategory.OTHER) it.category == FileCategory.OTHER || it.category == FileCategory.ARCHIVE else it.category == cat }
                    Column(
                        Modifier.width(104.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface)
                            .clickable { onCategory(tab) }.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(iconFor(cat), null, tint = MaterialTheme.colorScheme.primary)
                        Text(label, style = MaterialTheme.typography.titleMedium)
                        Text(if (scan.everScanned) "$n found" else "Not scanned", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            SectionTitle("Recently detected", Modifier.padding(bottom = 10.dp))
            if (files.isEmpty()) {
                AppCard {
                    Text(
                        if (scan.everScanned) "The last scan found nothing recoverable. See About & limitations for why this can happen."
                        else "Nothing yet. Run a scan to look for files in the Android trash.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(files.take(10), key = { it.id }) { f ->
                        FileThumb(f, Modifier.size(84.dp).clickable { onOpenFile(f.id) })
                    }
                }
            }
        }
        item {
            SectionTitle("Previous scans", Modifier.padding(bottom = 10.dp))
            if (history.isEmpty()) {
                AppCard { Text("No scans yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                AppCard(onClick = onHistory) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        history.take(3).forEach { r ->
                            Row {
                                Text(Format.date(r.timestampMs), Modifier.weight(1f))
                                Text(if (r.cancelled) "${r.total} (cancelled)" else "${r.total} found", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
