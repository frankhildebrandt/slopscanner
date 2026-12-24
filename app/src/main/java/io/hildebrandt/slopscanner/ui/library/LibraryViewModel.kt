package io.hildebrandt.slopscanner.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.hildebrandt.slopscanner.ScannerApplication
import io.hildebrandt.slopscanner.storage.ImportProgress
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.storage.Scan
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val OPEN_SCAN_KEY = "openScan"
private const val STOP_TIMEOUT_MS = 5_000L

/** What happens to new pages. */
sealed interface ImportState {
    data object Idle : ImportState
    data class Running(val progress: ImportProgress) : ImportState
    data object Failed : ImportState
}

class LibraryViewModel(application: Application, private val savedState: SavedStateHandle) :
    AndroidViewModel(application) {
    private val app = application as ScannerApplication

    /** All scans, or null while they are being loaded. */
    val scans: StateFlow<List<Scan>?> =
        app.scans.scans.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val openScanId: StateFlow<String?> = savedState.getStateFlow(OPEN_SCAN_KEY, null)

    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    /** Saves the pages as a new scan and opens it. */
    fun import(pages: NewPages) {
        viewModelScope.launch {
            _importState.value = try {
                open(app.pageImporter.create(pages) { _importState.value = ImportState.Running(it) })
                ImportState.Idle
            } catch (_: IOException) {
                ImportState.Failed
            }
        }
    }

    fun importFailureShown() {
        _importState.value = ImportState.Idle
    }

    fun open(id: String) {
        savedState[OPEN_SCAN_KEY] = id
    }

    fun close() {
        savedState[OPEN_SCAN_KEY] = null
    }

    fun delete(id: String) {
        close()
        app.scope.launch { app.scans.delete(id) }
    }
}
