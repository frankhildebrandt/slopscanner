package io.hildebrandt.slopscanner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import io.hildebrandt.slopscanner.ui.document.DocumentScreen
import io.hildebrandt.slopscanner.ui.document.DocumentViewModel
import io.hildebrandt.slopscanner.ui.library.LibraryScreen
import io.hildebrandt.slopscanner.ui.library.LibraryViewModel
import io.hildebrandt.slopscanner.ui.settings.SettingsScreen

/** Shows the list of scans, the one that is open, or the settings. */
@Composable
fun ScannerApp(library: LibraryViewModel) {
    val openScanId by library.openScanId.collectAsStateWithLifecycle()
    val scanId = openScanId
    var showsSettings by rememberSaveable { mutableStateOf(false) }
    if (scanId == null) {
        if (showsSettings) SettingsScreen(library.settings, onClose = { showsSettings = false })
        else LibraryScreen(library, onSettings = { showsSettings = true })
        return
    }
    BackHandler(onBack = library::close)
    key(scanId) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
            DocumentScreen(
                viewModel = viewModel { DocumentViewModel.create(scanId, this) },
                startPage = library.openPage,
                onClose = library::close,
                onDelete = { library.delete(scanId) },
            )
        }
    }
}
