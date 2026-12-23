package io.hildebrandt.slopscanner.ui.library

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.hildebrandt.slopscanner.ScannerApplication
import io.hildebrandt.slopscanner.recognition.cropToPage
import io.hildebrandt.slopscanner.storage.Scan
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val OPEN_SCAN_KEY = "openScan"
private const val STOP_TIMEOUT_MS = 5_000L

enum class ImportState { IDLE, RUNNING, FAILED }

/** The pages of a new document. [isCropped] is true if they already show nothing but the paper. */
class NewPages(val photos: List<Uri>, val isCropped: Boolean)

class LibraryViewModel(application: Application, private val savedState: SavedStateHandle) :
    AndroidViewModel(application) {
    private val app = application as ScannerApplication

    /** All scans, or null while they are being loaded. */
    val scans: StateFlow<List<Scan>?> =
        app.scans.scans.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val openScanId: StateFlow<String?> = savedState.getStateFlow(OPEN_SCAN_KEY, null)

    private val _importState = MutableStateFlow(ImportState.IDLE)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    /** Saves the pages as a new scan and opens it. */
    fun import(pages: NewPages) {
        viewModelScope.launch {
            _importState.value = ImportState.RUNNING
            _importState.value = try {
                open(app.scans.create(pages.photos.asFlow().map { load(it, pages.isCropped) }))
                ImportState.IDLE
            } catch (_: IOException) {
                ImportState.FAILED
            }
        }
    }

    fun importFailureShown() {
        _importState.value = ImportState.IDLE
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

    private suspend fun load(photo: Uri, isCropped: Boolean) =
        app.photoLoader.load(photo).let { if (isCropped) it else cropToPage(it) }
}
