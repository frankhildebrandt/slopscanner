package io.hildebrandt.slopscanner.ui.library

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.hildebrandt.slopscanner.ScannerApplication
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageShape
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.findFormat
import io.hildebrandt.slopscanner.recognition.cropToPage
import io.hildebrandt.slopscanner.storage.Scan
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val OPEN_SCAN_KEY = "openScan"
private const val STOP_TIMEOUT_MS = 5_000L

/** What happens to new pages. */
sealed interface ImportState {
    data object Idle : ImportState
    data class Running(val page: Int, val pageCount: Int) : ImportState
    data object Failed : ImportState
}

/** The pages of a new document. [isCropped] is true if they already show nothing but the paper. */
class NewPages(val photos: List<Uri>, val isCropped: Boolean)

class LibraryViewModel(application: Application, private val savedState: SavedStateHandle) :
    AndroidViewModel(application) {
    private val app = application as ScannerApplication

    /** All scans, or null while they are being loaded. */
    val scans: StateFlow<List<Scan>?> =
        app.scans.scans.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val openScanId: StateFlow<String?> = savedState.getStateFlow(OPEN_SCAN_KEY, null)

    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    /** Flattens the pages, saves them as a new scan and opens it. */
    fun import(pages: NewPages) {
        viewModelScope.launch {
            _importState.value = try {
                open(create(pages))
                ImportState.Idle
            } catch (_: IOException) {
                ImportState.Failed
            }
        }
    }

    private suspend fun create(pages: NewPages): String {
        val shapes = mutableListOf<PageShape>()
        val id = app.scans.create(flow {
            pages.photos.forEachIndexed { index, photo ->
                _importState.value = ImportState.Running(index + 1, pages.photos.size)
                val page = app.pageFlattener.flatten(load(photo, pages.isCropped))
                shapes += page.shape
                emit(page.photo)
            }
        })
        app.scans.saveStyle(id, PageStyle(findFormat(shapes), PageLook.COLOR))
        return id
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

    private suspend fun load(photo: Uri, isCropped: Boolean) =
        app.photoLoader.load(photo).let { if (isCropped) it else cropToPage(it) }
}
