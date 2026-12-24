package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.storage.NewPages
import io.hildebrandt.slopscanner.storage.Scan
import io.hildebrandt.slopscanner.ui.ActionBar
import io.hildebrandt.slopscanner.ui.MainAction
import io.hildebrandt.slopscanner.ui.SecondAction
import io.hildebrandt.slopscanner.ui.rememberDocumentScanner
import io.hildebrandt.slopscanner.ui.rememberPhotoPicker

/** The start screen: all scans and the two ways to add one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(viewModel: LibraryViewModel) {
    val scans by viewModel.scans.collectAsStateWithLifecycle()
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
        topBar = { TopAppBar(title = { AppName() }, actions = { LanguageAction() }) },
        bottomBar = { AddScanBar(enabled = importState !is ImportState.Running, viewModel::import) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            (importState as? ImportState.Running)?.let { ImportProgress(it) }
            scans?.let { ScanList(it, viewModel::open) }
        }
    }
}

@Composable
private fun AppName() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Bookmark()
        Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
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
private fun ImportProgress(state: ImportState.Running) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.importing, state.page + 1, state.pageCount))
        LinearProgressIndicator(progress = { (state.page + 0.5f) / state.pageCount }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun ScanList(scans: List<Scan>, onOpen: (String) -> Unit) {
    if (scans.isEmpty()) {
        EmptyLibrary()
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(scans, key = { it.id }) { ScanItem(it, onClick = { onOpen(it.id) }) }
    }
}
