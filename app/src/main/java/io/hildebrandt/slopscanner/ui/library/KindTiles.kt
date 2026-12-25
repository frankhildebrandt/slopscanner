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
import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.storage.KindCount
import io.hildebrandt.slopscanner.ui.icon
import io.hildebrandt.slopscanner.ui.label

private const val COLUMNS = 2

/** The tags and how many scans have them. */
@Composable
fun KindTiles(kinds: List<KindCount>, onOpen: (DocumentKind) -> Unit) = Column(
    Modifier.padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    for (row in kinds.chunked(COLUMNS)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (kind in row) KindTile(kind, Modifier.weight(1f), onClick = { onOpen(kind.kind) })
            if (row.size < COLUMNS) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun KindTile(kind: KindCount, modifier: Modifier, onClick: () -> Unit) = Card(
    onClick,
    modifier,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
) {
    Row(
        Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(kind.kind.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(kind.kind.label), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(kind.count.toString(), style = MaterialTheme.typography.labelLarge)
    }
}
