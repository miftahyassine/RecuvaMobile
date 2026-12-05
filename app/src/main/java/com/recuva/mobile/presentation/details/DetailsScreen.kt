package com.recuva.mobile.presentation.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.recuva.mobile.domain.model.Confidence
import com.recuva.mobile.domain.model.RecoverableFile
import com.recuva.mobile.domain.model.RecoverySource
import com.recuva.mobile.domain.usecase.Format
import com.recuva.mobile.presentation.MainViewModel
import com.recuva.mobile.presentation.components.AppCard
import com.recuva.mobile.presentation.components.ConfidenceBadge
import com.recuva.mobile.presentation.components.EmptyState
import com.recuva.mobile.presentation.components.FileThumb
import com.recuva.mobile.presentation.components.ScreenHeader

fun detailRows(f: RecoverableFile): List<Pair<String, String>> {
    val unknown = "Not available"
    return listOf(
        "Name" to f.name,
        "Original path" to (f.originalPath ?: unknown),
        "Currently stored at" to (f.foundAt ?: unknown),
        "MIME type" to f.mimeType,
        "Extension" to (f.extension.ifEmpty { unknown }),
        "File format" to (f.extension.uppercase().ifEmpty { f.mimeType }),
        "File size" to "${Format.size(f.sizeBytes)} (${f.sizeBytes} bytes)",
        "Creation date" to "Not recorded by Android",
        "Modified" to (f.modifiedAtMs?.let { Format.date(it) } ?: unknown),
        "Deletion date" to "Unknown (Android does not record it)",
        "Auto-purge date" to (f.expiresAtMs?.let { Format.date(it) } ?: unknown),
        "Resolution" to (if (f.width != null && f.height != null) "${f.width} × ${f.height}" else unknown),
        "Duration" to (f.durationMs?.let { Format.duration(it) } ?: unknown),
        "Recovery source" to f.source.label,
        "Recovery confidence" to f.confidence.label,
        "Evidence" to f.evidence,
        "Current state" to stateOf(f)
    )
}

private fun stateOf(f: RecoverableFile): String = when {
    f.confidence == Confidence.NOT_RECOVERABLE -> "Detected, but content cannot be recovered"
    f.source == RecoverySource.MEDIASTORE_TRASH -> "In Android trash — can be copied out"
    f.source == RecoverySource.ORPHAN_FRAGMENT -> "Orphaned fragment — may be partial"
    else -> "In a trash/recycle location — can be copied out"
}

@Composable
fun DetailsScreen(vm: MainViewModel, id: String, onBack: () -> Unit) {
    val files by vm.files.collectAsStateWithLifecycle()
    val file = files.firstOrNull { it.id == id }
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(id) { vm.enrich(id) }

    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader("File details", onBack)
        if (file == null) {
            EmptyState(Icons.Rounded.Description, "File not available", "This item is no longer in the current scan results.")
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    FileThumb(file, Modifier.size(72.dp))
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(file.name, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        ConfidenceBadge(file.confidence)
                    }
                }
                AppCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        detailRows(file).forEach { (k, v) ->
                            Column {
                                Text(k, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(v, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { clipboard.setText(AnnotatedString(detailRows(file).joinToString("\n") { "${it.first}: ${it.second}" })) },
                    modifier = Modifier.fillMaxWidth()
                ) { Icon(Icons.Rounded.ContentCopy, null); Text("  Copy file information") }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
