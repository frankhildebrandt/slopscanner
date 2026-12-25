package io.hildebrandt.slopscanner.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.ui.ActionBar
import io.hildebrandt.slopscanner.ui.ImportView
import io.hildebrandt.slopscanner.ui.MainAction
import io.hildebrandt.slopscanner.ui.SecondAction
import io.hildebrandt.slopscanner.ui.rememberDocumentScanner
import io.hildebrandt.slopscanner.ui.rememberFindingActions
import io.hildebrandt.slopscanner.ui.rememberPhotoPicker

/** Everything outside of an open scan, with a search and the two ways to add a scan always at hand. */
@Composable
fun LibraryScreen(viewModel: LibraryViewModel, onSettings: () -> Unit) {
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val failureMessage = stringResource(R.string.import_failed)

    LaunchedEffect(importState) {
        if (importState == ImportState.Failed) {
            snackbar.showSnackbar(failureMessage)
            viewModel.importFailureShown()
        }
    }

    BackHandler(enabled = viewModel.place != LibraryPlace.Start, onBack = viewModel::showStart)
    Scaffold(
        topBar = {
            LibraryBar(viewModel.place, viewModel.query, onQuery = { viewModel.query = it }, onBack = viewModel::showStart, onSettings)
        },
        bottomBar = { AddScanBar(enabled = importState !is ImportState.Running, viewModel::import) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            val state = importState
            if (state is ImportState.Running) ImportView(state.progress) else LibraryContent(viewModel, snackbar)
        }
    }
}

/** The search covers the place it was started from. */
@Composable
private fun LibraryContent(viewModel: LibraryViewModel, snackbar: SnackbarHostState) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val screens = rememberSaveableStateHolder()
    val place = viewModel.place
    when {
        viewModel.query != null || place == LibraryPlace.Scans -> selection?.let {
            ScanList(it, isSearch = !viewModel.query.isNullOrBlank(), onTag = { tag -> viewModel.tag = tag }, viewModel::open)
        }
        place is LibraryPlace.Directory -> overview?.let {
            DirectoryList(it.entriesOf(place.kind), rememberFindingActions(snackbar), viewModel::open)
        }
        else -> screens.SaveableStateProvider("start") {
            overview?.let { StartView(it, viewModel::open, viewModel::showScans, viewModel::showDirectory) }
        }
    }
}

@Composable
private fun AddScanBar(enabled: Boolean, onPages: (NewPages) -> Unit) {
    val scan = rememberDocumentScanner(onPages)
    val pick = rememberPhotoPicker(onPages)
    ActionBar {
        SecondAction(R.drawable.ic_photo_library, R.string.gallery, enabled, pick)
        MainAction(R.drawable.ic_document_scanner, R.string.scan, enabled, scan)
    }
}
