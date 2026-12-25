package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.ui.label

/** Lets the user see only the scans with one of the [tags]. Another tap on it brings back all scans. */
@Composable
fun TagFilter(tags: List<DocumentTag>, selected: DocumentTag?, onSelect: (DocumentTag?) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (tag in tags) {
            FilterChip(
                selected = tag == selected,
                onClick = { onSelect(tag.takeIf { it != selected }) },
                label = { Text(stringResource(tag.label)) },
            )
        }
    }
}
