package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.storage.TagCount
import io.hildebrandt.slopscanner.ui.icon
import io.hildebrandt.slopscanner.ui.label

private const val COLUMNS = 2

/** The tags and how many scans have them. */
@Composable
fun TagTiles(tags: List<TagCount>, onOpen: (DocumentTag) -> Unit) = Column(
    Modifier.padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    for (row in tags.chunked(COLUMNS)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (count in row) TagTile(count, Modifier.weight(1f), onClick = { onOpen(count.tag) })
            if (row.size < COLUMNS) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun TagTile(count: TagCount, modifier: Modifier, onClick: () -> Unit) = Card(
    onClick,
    modifier,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
) {
    Row(
        Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(count.tag.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(count.tag.label), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(count.count.toString(), style = MaterialTheme.typography.labelLarge)
    }
}
