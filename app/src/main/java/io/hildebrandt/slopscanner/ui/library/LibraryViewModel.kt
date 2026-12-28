package io.hildebrandt.slopscanner.ui.library

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.hildebrandt.slopscanner.ScannerApplication
import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.finding.FindingKind
import io.hildebrandt.slopscanner.storage.ImportProgress
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.storage.Overview
import io.hildebrandt.slopscanner.route.OfflineMaps
import io.hildebrandt.slopscanner.storage.PhotoCompressor
import io.hildebrandt.slopscanner.storage.ScanSelection
import io.hildebrandt.slopscanner.storage.Settings
import io.hildebrandt.slopscanner.storage.select
import io.hildebrandt.slopscanner.storage.toNewPages
import io.hildebrandt.slopscanner.storage.toOverview
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val OPEN_SCAN_KEY = "openScan"
private const val OPEN_PAGE_KEY = "openPage"
private const val STOP_TIMEOUT_MS = 5_000L

/** What happens to new pages. */
sealed interface ImportState {
    data object Idle : ImportState
    data class Running(val progress: ImportProgress) : ImportState
    data object Failed : ImportState
}

class LibraryViewModel(application: Application, private val savedState: SavedStateHandle) :
    AndroidViewModel(application) {
    private val scanner = (application as ScannerApplication).scanner

    val settings: Settings get() = scanner.settings
    val photoCompressor: PhotoCompressor get() = scanner.photoCompressor
    val offlineMaps: OfflineMaps get() = scanner.offlineMaps

    var place by mutableStateOf<LibraryPlace>(LibraryPlace.Start)
        private set

    /** What to look for in all scans. Null as long as the user does not search. */
    var query by mutableStateOf<String?>(null)

    /** The tag that all shown scans have. Null for all scans. */
    var tag by mutableStateOf<DocumentTag?>(null)

    private val scans = scanner.scans.scans.shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), replay = 1)

    /** Null while the scans are being loaded. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val overview: StateFlow<Overview?> = scans
        .mapLatest { it.toOverview() }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** The scans that fit the query and the tag, or null while they are being loaded. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val selection: StateFlow<ScanSelection?> = combine(scans, snapshotFlow { tag to query.orEmpty() }, ::Pair)
        .mapLatest { (scans, filter) -> scans.select(filter.first, filter.second) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** All scans are shown again as soon as the user searches from there. */
    fun showStart() {
        tag = null
        place = LibraryPlace.Start
    }

    /** Shows the scans with a [tag], or all of them. */
    fun showScans(tag: DocumentTag?) {
        this.tag = tag
        place = LibraryPlace.Scans
    }

    fun showDirectory(kind: FindingKind) {
        place = LibraryPlace.Directory(kind)
    }

    val openScanId: StateFlow<String?> = savedState.getStateFlow(OPEN_SCAN_KEY, null)

    /** The page to show first, or null for all of them. */
    val openPage: Int? get() = savedState[OPEN_PAGE_KEY]

    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState.asStateFlow()

    /** Saves the pages as a new scan and opens it. */
    fun import(pages: NewPages) = importPages { pages }

    /** Makes a new scan out of photos and PDFs from another app. */
    fun importFiles(files: List<Uri>) = importPages { getApplication<ScannerApplication>().contentResolver.toNewPages(files) }

    /** Shows all scans again, so that the new scan is not hidden afterwards. */
    private fun importPages(findPages: suspend () -> NewPages) {
        tag = null
        viewModelScope.launch {
            _importState.value = try {
                open(scanner.pageImporter.create(findPages()) { _importState.value = ImportState.Running(it) })
                ImportState.Idle
            } catch (_: IOException) {
                ImportState.Failed
            }
        }
    }

    fun importFailureShown() {
        _importState.value = ImportState.Idle
    }

    fun open(id: String, page: Int? = null) {
        savedState[OPEN_PAGE_KEY] = page
        savedState[OPEN_SCAN_KEY] = id
    }

    /** Opens a scan that may have been deleted since the user was notified about it. */
    fun openIfPresent(id: String) {
        viewModelScope.launch { if (scanner.scans.scans.first().any { it.id == id }) open(id) }
    }

    fun close() {
        savedState[OPEN_SCAN_KEY] = null
    }

    /** If that fails, the scan just stays in the list. */
    fun delete(id: String) {
        close()
        scanner.scope.launch {
            try {
                scanner.scans.delete(id)
            } catch (_: IOException) {
            }
        }
    }
}
