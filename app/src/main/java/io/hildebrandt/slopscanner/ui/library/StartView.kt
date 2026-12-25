package io.hildebrandt.slopscanner.ui.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.finding.FindingKind
import io.hildebrandt.slopscanner.storage.Overview

/** The latest scans, and the ways to all others: by their tag, or by what was found in them. */
@Composable
fun StartView(
    overview: Overview,
    onOpen: (id: String) -> Unit,
    onScans: (DocumentKind?) -> Unit,
    onDirectory: (FindingKind) -> Unit,
) {
    if (overview.recent.isEmpty()) {
        EmptyLibrary()
        return
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Section(R.string.recent_scans, action = { TextButton({ onScans(null) }) { Text(stringResource(R.string.show_all)) } }) {
            RecentScans(overview.recent, onOpen)
        }
        if (overview.kinds.isNotEmpty()) Section(R.string.tags) { KindTiles(overview.kinds, onScans) }
        if (overview.directory.isNotEmpty()) Section(R.string.directory) { DirectoryCard(overview.directory, onDirectory) }
    }
}

@Composable
private fun Section(@StringRes title: Int, action: @Composable () -> Unit = {}, content: @Composable () -> Unit) = Column {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(title),
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        action()
    }
    content()
}
