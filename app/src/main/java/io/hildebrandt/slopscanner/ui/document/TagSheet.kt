package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.ui.label
import java.text.Collator

/** Lets the user correct the [tags] that were recognized. All that there are can be found by their first letter. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagSheet(tags: Set<DocumentTag>, onToggle: (DocumentTag) -> Unit, onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val choices = remember(resources) {
        DocumentTag.entries.map { it to resources.getString(it.label) }.sortedWith(compareBy(Collator.getInstance()) { it.second })
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Text(stringResource(R.string.tags), Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.headlineSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((tag, label) in choices) {
                    FilterChip(selected = tag in tags, onClick = { onToggle(tag) }, label = { Text(label) })
                }
            }
        }
    }
}
