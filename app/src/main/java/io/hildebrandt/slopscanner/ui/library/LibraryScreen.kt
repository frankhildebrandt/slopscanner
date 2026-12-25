package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.storage.ScanMatch
import io.hildebrandt.slopscanner.ui.ActionBar
import io.hildebrandt.slopscanner.ui.ImportView
import io.hildebrandt.slopscanner.ui.MainAction
import io.hildebrandt.slopscanner.ui.SecondAction
import io.hildebrandt.slopscanner.ui.rememberDocumentScanner
import io.hildebrandt.slopscanner.ui.rememberPhotoPicker

/** The start screen: all scans, a search for them and the two ways to add one. */
@Composable
fun LibraryScreen(viewModel: LibraryViewModel, onSettings: () -> Unit) {
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val failureMessage = stringResource(R.string.import_failed)

    LaunchedEffect(importState) {
        if (importState == ImportState.Failed) {
            snackbar.showSnackbar(failureMessage)
            viewModel.importFailureShown()
        }
    }

    Scaffold(
        topBar = { LibraryBar(viewModel.query, onQuery = { viewModel.query = it }, onSettings) },
        bottomBar = { AddScanBar(enabled = importState !is ImportState.Running, viewModel::import) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            val state = importState
            if (state is ImportState.Running) ImportView(state.progress)
            else selection?.let {
                KindFilter(it.kinds, it.kind) { kind -> viewModel.kind = kind }
                ScanList(it.matches, isSearch = !viewModel.query.isNullOrBlank(), viewModel::open)
            }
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

@Composable
private fun ScanList(matches: List<ScanMatch>, isSearch: Boolean, onOpen: (id: String, page: Int?) -> Unit) {
    if (matches.isEmpty()) {
        if (isSearch) NothingFound() else EmptyLibrary()
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(matches, key = { it.scan.id }) { ScanItem(it, onClick = { onOpen(it.scan.id, it.excerpt?.index) }) }
    }
}

@Composable
private fun NothingFound() {
    Text(
        stringResource(R.string.nothing_found),
        modifier = Modifier.fillMaxWidth().padding(40.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
