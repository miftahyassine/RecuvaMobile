@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.recuva.mobile.presentation.results

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.recuva.mobile.domain.model.Confidence
import com.recuva.mobile.domain.model.FileCategory
import com.recuva.mobile.domain.model.RecoverableFile
import com.recuva.mobile.domain.usecase.Format
import com.recuva.mobile.presentation.MainViewModel
import com.recuva.mobile.presentation.components.ConfidenceBadge
import com.recuva.mobile.presentation.components.EmptyState
import com.recuva.mobile.presentation.components.FileThumb
import com.recuva.mobile.presentation.components.GradientButton
import com.recuva.mobile.presentation.components.ScreenHeader

enum class ResultTab(val label: String) {
    ALL("All"), PHOTO("Photos"), VIDEO("Videos"), AUDIO("Audio"), DOCUMENT("Documents"), OTHER("Other");

    fun matches(c: FileCategory) = when (this) {
        ALL -> true
        PHOTO -> c == FileCategory.PHOTO
        VIDEO -> c == FileCategory.VIDEO
        AUDIO -> c == FileCategory.AUDIO
        DOCUMENT -> c == FileCategory.DOCUMENT
        OTHER -> c == FileCategory.OTHER || c == FileCategory.ARCHIVE
    }
}

enum class SortMode(val label: String) { DATE("Date"), SIZE("Size"), TYPE("File type") }

@Composable
fun ResultsScreen(
    vm: MainViewModel, initialTab: String,
    onBack: () -> Unit, onOpen: (String) -> Unit, onRestoreStarted: () -> Unit,
    onAbout: () -> Unit, onScan: () -> Unit
) {
    val files by vm.files.collectAsStateWithLifecycle()
    val selection by vm.selection.collectAsStateWithLifecycle()
    val scan by vm.scan.collectAsStateWithLifecycle()

    var tabName by rememberSaveable { mutableStateOf(initialTab) }
    val tab = ResultTab.values().firstOrNull { it.name == tabName } ?: ResultTab.ALL
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var sortName by rememberSaveable { mutableStateOf(SortMode.DATE.name) }
    val sort = SortMode.valueOf(sortName)
    var grid by rememberSaveable { mutableStateOf(true) }
    var sortMenu by remember { mutableStateOf(false) }

    val visible = remember(files, tab, query, sort) {
        files.filter { tab.matches(it.category) && (query.isBlank() || it.name.contains(query, ignoreCase = true)) }
            .let { list ->
                when (sort) {
                    SortMode.DATE -> list.sortedByDescending { it.modifiedAtMs ?: 0L }
                    SortMode.SIZE -> list.sortedByDescending { it.sizeBytes }
                    SortMode.TYPE -> list.sortedWith(compareBy<RecoverableFile> { it.extension }.thenBy { it.name.lowercase() })
                }
            }
    }
    val visibleIds = visible.map { it.id }
    val allSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selection }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) { vm.startRestore(uri); onRestoreStarted() }
    }

    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        ScreenHeader(
            title = if (selection.isNotEmpty()) "${selection.size} selected" else "Scan results",
            onBack = if (selection.isNotEmpty()) ({ vm.clearSelection() }) else onBack
        ) {
            IconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                Icon(if (searching) Icons.Rounded.Close else Icons.Rounded.Search, "Search")
            }
            IconButton(onClick = { if (allSelected) vm.deselect(visibleIds) else vm.selectAll(visibleIds) }) {
                Icon(Icons.Rounded.SelectAll, if (allSelected) "Deselect all" else "Select all")
            }
            Box {
                IconButton(onClick = { sortMenu = true }) { Icon(Icons.Rounded.Sort, "Sort") }
                DropdownMenu(sortMenu, { sortMenu = false }) {
                    SortMode.values().forEach { m ->
                        DropdownMenuItem(
                            text = { Text("Sort by ${m.label.lowercase()}" + if (m == sort) "  ✓" else "") },
                            onClick = { sortName = m.name; sortMenu = false }
                        )
                    }
                }
            }
            IconButton(onClick = { grid = !grid }) {
                if (grid) Icon(Icons.AutoMirrored.Rounded.ViewList, "List view") else Icon(Icons.Rounded.GridView, "Grid view")
            }
        }
        if (searching) {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text("Search by file name") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ResultTab.values().toList()) { t ->
                val n = files.count { t.matches(it.category) }
                FilterChip(selected = t == tab, onClick = { tabName = t.name }, label = { Text("${t.label} ($n)") })
            }
        }

        Box(Modifier.weight(1f)) {
            when {
                files.isEmpty() -> EmptyState(
                    icon = Icons.Rounded.RestoreFromTrash,
                    title = if (scan.everScanned) "Nothing recoverable found" else "No scan yet",
                    message = if (scan.everScanned)
                        "That is a genuine result: no files are currently in the Android trash or in readable trash folders. Android does not allow ordinary apps to undelete data that was permanently removed."
                    else "Run a scan to look for files that are still recoverable."
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GradientButton("Scan again", Icons.Rounded.Search, onClick = onScan, modifier = Modifier.width(220.dp))
                        TextButton(onClick = onAbout) { Text("Why might this be empty?") }
                    }
                }
                visible.isEmpty() -> EmptyState(
                    icon = Icons.Rounded.Search, title = "No matches",
                    message = "No items match this category or search."
                )
                grid -> LazyVerticalGrid(
                    GridCells.Adaptive(112.dp), contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visible, key = { it.id }) { f ->
                        val sel = f.id in selection
                        Column(
                            Modifier.clip(RoundedCornerShape(16.dp)).combinedClickable(
                                onClick = { if (selection.isNotEmpty()) vm.toggleSelect(f.id) else onOpen(f.id) },
                                onLongClick = { vm.toggleSelect(f.id) }
                            )
                        ) {
                            Box {
                                FileThumb(f, Modifier.fillMaxWidth().aspectRatio(1f))
                                Checkbox(sel, { vm.toggleSelect(f.id) }, Modifier.align(Alignment.TopEnd))
                                Box(Modifier.align(Alignment.BottomStart).padding(6.dp)) { ConfidenceBadge(f.confidence) }
                            }
                            Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                            Text(Format.size(f.sizeBytes), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                else -> LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visible, key = { it.id }) { f ->
                        val sel = f.id in selection
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .combinedClickable(
                                    onClick = { if (selection.isNotEmpty()) vm.toggleSelect(f.id) else onOpen(f.id) },
                                    onLongClick = { vm.toggleSelect(f.id) }
                                ).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FileThumb(f, Modifier.size(56.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    buildString {
                                        append(f.extension.uppercase().ifEmpty { "FILE" }).append(" · ").append(Format.size(f.sizeBytes))
                                        f.modifiedAtMs?.let { append(" · ").append(Format.date(it)) }
                                    },
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(f.source.label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                ConfidenceBadge(f.confidence)
                                Checkbox(sel, { vm.toggleSelect(f.id) })
                            }
                        }
                    }
                }
            }
        }

        if (selection.isNotEmpty()) {
            val restorable = files.count { it.id in selection && it.confidence != Confidence.NOT_RECOVERABLE }
            Surface(tonalElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (restorable < selection.size) {
                        Text("${selection.size - restorable} selected item(s) are marked not recoverable and will likely fail.",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                    GradientButton("Restore ${selection.size} file(s) to a folder…", Icons.Rounded.RestoreFromTrash, Modifier.fillMaxWidth()) { picker.launch(null) }
                }
            }
        }
    }
}
