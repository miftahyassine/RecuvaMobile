package com.recuva.mobile.presentation

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.recuva.mobile.data.local.LocalStore
import com.recuva.mobile.data.local.StorageReader
import com.recuva.mobile.data.repository.MetadataExtractor
import com.recuva.mobile.data.repository.RestoreEngine
import com.recuva.mobile.data.repository.RootShell
import com.recuva.mobile.data.repository.ScanController
import com.recuva.mobile.data.repository.ScanEngine
import com.recuva.mobile.domain.model.AppSettings
import com.recuva.mobile.domain.model.FileCategory
import com.recuva.mobile.domain.model.RecoverableFile
import com.recuva.mobile.domain.model.RestoreOutcome
import com.recuva.mobile.domain.model.ScanOptions
import com.recuva.mobile.domain.model.ScanRecord
import com.recuva.mobile.domain.model.StorageInfo
import com.recuva.mobile.domain.model.ThemeMode
import com.recuva.mobile.services.Notifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanUiState(
    val running: Boolean = false,
    val paused: Boolean = false,
    val stage: String = "",
    val stageIndex: Int = 0,
    val stageCount: Int = 1,
    val found: Int = 0,
    val perCategory: Map<FileCategory, Int> = emptyMap(),
    val notes: List<String> = emptyList(),
    val finished: Boolean = false,
    val cancelled: Boolean = false,
    val everScanned: Boolean = false
)

data class RestoreUiState(
    val running: Boolean = false,
    val current: String = "",
    val done: Int = 0,
    val total: Int = 0,
    val finished: Boolean = false,
    val outcomes: List<RestoreOutcome> = emptyList()
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext
    private val store = LocalStore(ctx)
    private val engine = ScanEngine(ctx)
    private val restoreEngine = RestoreEngine(ctx)
    private var controller = ScanController()
    private var scanJob: Job? = null
    private var restoreJob: Job? = null

    private val _settings = MutableStateFlow(store.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()
    private val _history = MutableStateFlow(store.loadHistory())
    val history: StateFlow<List<ScanRecord>> = _history.asStateFlow()
    private val _scan = MutableStateFlow(ScanUiState())
    val scan: StateFlow<ScanUiState> = _scan.asStateFlow()
    private val _files = MutableStateFlow<List<RecoverableFile>>(emptyList())
    val files: StateFlow<List<RecoverableFile>> = _files.asStateFlow()
    private val _selection = MutableStateFlow<Set<String>>(emptySet())
    val selection: StateFlow<Set<String>> = _selection.asStateFlow()
    private val _restore = MutableStateFlow(RestoreUiState())
    val restore: StateFlow<RestoreUiState> = _restore.asStateFlow()
    private val _storage = MutableStateFlow(StorageReader.read())
    val storage: StateFlow<StorageInfo> = _storage.asStateFlow()
    private val _rootAvailable = MutableStateFlow<Boolean?>(null)
    val rootAvailable: StateFlow<Boolean?> = _rootAvailable.asStateFlow()

    fun fileById(id: String): RecoverableFile? = _files.value.firstOrNull { it.id == id }
    fun refreshStorage() { _storage.value = StorageReader.read() }

    // ---------- scanning ----------
    fun startScan() {
        if (_scan.value.running) return
        val ctl = ScanController()
        controller = ctl
        _files.value = emptyList()
        _selection.value = emptySet()
        _scan.value = ScanUiState(running = true, stage = "Preparing…", everScanned = true)
        val started = System.currentTimeMillis()
        val buffer = ArrayList<RecoverableFile>()
        val counts = HashMap<FileCategory, Int>()
        val s = _settings.value

        scanJob = viewModelScope.launch(Dispatchers.IO) {
            var cancelled = false
            var notes: List<String> = emptyList()
            fun publish() {
                _files.value = buffer.toList()
                _scan.update { it.copy(found = buffer.size, perCategory = counts.toMap()) }
            }
            try {
                notes = engine.scan(
                    ScanOptions(s.scanFolders, s.scanRoot), ctl,
                    onStage = { label, idx, total -> _scan.update { it.copy(stage = label, stageIndex = idx, stageCount = total) } },
                    onFile = { f ->
                        buffer.add(f)
                        counts[f.category] = (counts[f.category] ?: 0) + 1
                        if (buffer.size % 20 == 0) publish()
                    }
                )
            } catch (e: CancellationException) {
                cancelled = true
            } catch (e: Exception) {
                Log.e(TAG, "Scan failed", e)
                notes = listOf("Scan stopped by an error: ${e.message}")
            }
            publish()
            val rec = ScanRecord(
                timestampMs = System.currentTimeMillis(), durationMs = System.currentTimeMillis() - started,
                total = buffer.size, perCategory = counts.mapKeys { it.key.name }, cancelled = cancelled
            )
            _history.value = (listOf(rec) + _history.value).take(30)
            store.saveHistory(_history.value)
            _scan.update { it.copy(running = false, paused = false, finished = true, cancelled = cancelled, notes = notes, stage = "") }
        }
    }

    fun togglePause() {
        if (controller.isPaused) controller.resume() else controller.pause()
        _scan.update { it.copy(paused = controller.isPaused) }
    }

    fun cancelScan() { scanJob?.cancel() }
    fun clearScanFinished() { _scan.update { it.copy(finished = false) } }

    /** Metadata (dimensions/duration) is read lazily for the open item and cached in the list. */
    fun enrich(id: String) {
        val f = fileById(id) ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val e = MetadataExtractor.enrich(ctx, f)
            if (e != f) _files.update { l -> l.map { if (it.id == id) e else it } }
        }
    }

    // ---------- selection ----------
    fun toggleSelect(id: String) = _selection.update { if (id in it) it - id else it + id }
    fun selectAll(ids: Collection<String>) { _selection.value = _selection.value + ids }
    fun deselect(ids: Collection<String>) { _selection.value = _selection.value - ids.toSet() }
    fun clearSelection() { _selection.value = emptySet() }

    // ---------- restore ----------
    fun startRestore(tree: Uri) {
        val chosen = _files.value.filter { it.id in _selection.value }
        if (chosen.isEmpty() || _restore.value.running) return
        _restore.value = RestoreUiState(running = true, total = chosen.size)
        restoreJob = viewModelScope.launch(Dispatchers.IO) {
            val outcomes = try {
                restoreEngine.restore(chosen, tree) { done, current ->
                    _restore.update { it.copy(done = done, current = current) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Restore failed", e)
                chosen.map { RestoreOutcome(it.name, null, false, e.message ?: "Restore failed", 0) }
            }
            val ok = outcomes.count { it.success }
            Notifier.restoreFinished(ctx, ok, outcomes.size - ok)
            _restore.value = RestoreUiState(finished = true, total = chosen.size, done = chosen.size, outcomes = outcomes)
        }
    }

    fun resetRestore() { _restore.value = RestoreUiState() }

    // ---------- settings ----------
    private fun update(block: (AppSettings) -> AppSettings) {
        _settings.value = block(_settings.value)
        store.saveSettings(_settings.value)
    }
    fun setTheme(m: ThemeMode) = update { it.copy(themeMode = m) }
    fun setScanFolders(v: Boolean) = update { it.copy(scanFolders = v) }
    fun setScanRoot(v: Boolean) = update { it.copy(scanRoot = v) }
    fun setOnboarded() = update { it.copy(onboarded = true) }
    fun clearHistory() { store.clearHistory(); _history.value = emptyList() }

    fun checkRoot() {
        _rootAvailable.value = null
        viewModelScope.launch(Dispatchers.IO) { _rootAvailable.value = RootShell.isAvailable() }
    }

    companion object { private const val TAG = "RecuvaVM" }
}
