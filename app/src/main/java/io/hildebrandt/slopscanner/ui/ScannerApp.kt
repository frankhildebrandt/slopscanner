package io.hildebrandt.slopscanner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import io.hildebrandt.slopscanner.ui.document.DocumentScreen
import io.hildebrandt.slopscanner.ui.document.DocumentViewModel
import io.hildebrandt.slopscanner.ui.library.LibraryScreen
import io.hildebrandt.slopscanner.ui.library.LibraryViewModel

/** Shows the list of scans or the one that is open. */
@Composable
fun ScannerApp(library: LibraryViewModel = viewModel()) {
    val openScanId by library.openScanId.collectAsStateWithLifecycle()
    val scanId = openScanId
    if (scanId == null) {
        LibraryScreen(library)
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
