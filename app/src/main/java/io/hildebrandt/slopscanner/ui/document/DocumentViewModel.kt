package io.hildebrandt.slopscanner.ui.document

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.hildebrandt.slopscanner.ScannerApplication
import io.hildebrandt.slopscanner.model.ModelInstaller
import io.hildebrandt.slopscanner.model.ModelState
import io.hildebrandt.slopscanner.route.OpenRoute
import io.hildebrandt.slopscanner.session.DocumentPage
import io.hildebrandt.slopscanner.session.OpenDocument
import io.hildebrandt.slopscanner.session.Scanner
import io.hildebrandt.slopscanner.stay.OpenReminder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MS = 5_000L

/** Keeps a document open while its screen is rebuilt, and follows the download of the language model. */
class DocumentViewModel(scanId: String, private val scanner: Scanner, private val installer: ModelInstaller) : ViewModel() {
    val document = OpenDocument(scanId, scanner, viewModelScope)

    val modelState: StateFlow<ModelState> = installer.states.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        if (installer.isInstalled) ModelState.Ready else ModelState.Missing,
    )

    val reminder: OpenReminder by lazy { document.openReminder() }

    private var route: OpenRoute? = null

    /** Keeps the last search for a route, so that nothing has to be tapped again if the user comes back to its page. */
    fun openRoute(page: DocumentPage): OpenRoute =
        route?.takeIf { it.file == page.original } ?: document.openRoute(page).also { route = it }

    /** Watches the hotels, now that the user has allowed it. */
    fun refreshReminders() {
        viewModelScope.launch { scanner.stayReminders.refresh() }
    }

    /** Forgets what has been tapped, so that the route that was saved is shown the next time. */
    fun closeRoute() {
        route = null
    }

    fun downloadModel() = installer.start()

    fun cancelDownload() = installer.cancel()

    companion object {
        fun create(scanId: String, extras: CreationExtras): DocumentViewModel {
            val app = extras[APPLICATION_KEY] as ScannerApplication
            return DocumentViewModel(scanId, app.scanner, app.installer)
        }
    }
}
