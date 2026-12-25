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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.storage.ScanSelection

/** The scans that were found below the kinds to choose from. */
@Composable
fun ScanList(
    selection: ScanSelection,
    isSearch: Boolean,
    onKind: (DocumentKind?) -> Unit,
    onOpen: (id: String, page: Int?) -> Unit,
) = Column {
    KindFilter(selection.kinds, selection.kind, onKind)
    if (selection.matches.isEmpty()) {
        if (isSearch) NothingFound() else EmptyLibrary()
        return@Column
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(selection.matches, key = { it.scan.id }) { ScanItem(it, onClick = { onOpen(it.scan.id, it.excerpt?.index) }) }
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
