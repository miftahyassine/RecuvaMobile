package com.recuva.mobile.presentation.restore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.recuva.mobile.domain.usecase.Format
import com.recuva.mobile.presentation.MainViewModel
import com.recuva.mobile.presentation.components.AppCard
import com.recuva.mobile.presentation.components.GradientButton
import com.recuva.mobile.presentation.components.ScreenHeader
import com.recuva.mobile.presentation.theme.Brand

@Composable
fun RestoreProgressScreen(vm: MainViewModel, onFinished: () -> Unit) {
    val r by vm.restore.collectAsStateWithLifecycle()
    LaunchedEffect(r.finished) { if (r.finished) onFinished() }
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Text("Restoring files…", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { if (r.total == 0) 0f else r.done.toFloat() / r.total },
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text("${r.done} of ${r.total}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (r.current.isNotEmpty()) Text(r.current, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Text("Originals are copied, never modified or moved.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun RestoreResultScreen(vm: MainViewModel, onDone: () -> Unit) {
    val r by vm.restore.collectAsStateWithLifecycle()
    val ok = r.outcomes.count { it.success }
    val failed = r.outcomes.size - ok
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader("Restoration results")
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (failed == 0) "All files restored" else "$ok restored, $failed failed", style = MaterialTheme.typography.titleLarge)
            Text("Total copied: ${Format.size(r.outcomes.sumOf { it.bytes })}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(r.outcomes) { o ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (o.success) Icons.Rounded.CheckCircle else Icons.Rounded.Warning, null, tint = if (o.success) Brand.good else Brand.bad)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(o.savedAs ?: o.fileName, style = MaterialTheme.typography.titleMedium)
                            if (o.savedAs != null && o.savedAs != o.fileName) Text("Renamed to avoid overwriting an existing file", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(o.message, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Column(Modifier.padding(20.dp)) { GradientButton("Done", modifier = Modifier.fillMaxWidth(), onClick = onDone) }
    }
}
