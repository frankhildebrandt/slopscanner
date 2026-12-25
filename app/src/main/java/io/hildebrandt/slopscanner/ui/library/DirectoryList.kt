package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.storage.DirectoryEntry
import io.hildebrandt.slopscanner.storage.Scan
import io.hildebrandt.slopscanner.ui.FindingActions
import io.hildebrandt.slopscanner.ui.FindingItem

/** What was found in the scans, each with the ways back to where it comes from. */
@Composable
fun DirectoryList(entries: List<DirectoryEntry>, actions: FindingActions, onOpen: (id: String) -> Unit) = LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    items(entries) { entry ->
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            FindingItem(entry.finding, actions)
            ScanChips(entry.scans, onOpen)
        }
    }
}

@Composable
private fun ScanChips(scans: List<Scan>, onOpen: (id: String) -> Unit) = LazyRow(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
) {
    items(scans, key = { it.id }) { scan ->
        AssistChip(
            onClick = { onOpen(scan.id) },
            label = {
                Text(
                    scan.title ?: stringResource(R.string.untitled),
                    Modifier.widthIn(max = 240.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(painterResource(R.drawable.ic_description), contentDescription = null, Modifier.size(18.dp)) },
        )
    }
}
