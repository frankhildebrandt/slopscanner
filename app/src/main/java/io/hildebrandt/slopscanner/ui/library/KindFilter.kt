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
import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.ui.label

/** Lets the user see only one of the [kinds]. Another tap on it brings back all scans. */
@Composable
fun KindFilter(kinds: List<DocumentKind>, selected: DocumentKind?, onSelect: (DocumentKind?) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (kind in kinds) {
            FilterChip(
                selected = kind == selected,
                onClick = { onSelect(kind.takeIf { it != selected }) },
                label = { Text(stringResource(kind.label)) },
            )
        }
    }
}
