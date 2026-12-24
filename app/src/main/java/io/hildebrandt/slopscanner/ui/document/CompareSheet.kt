package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.session.Comparison

/** A longer text is scrolled within its field so that the photo stays visible above the keyboard. */
private const val MAX_LINES = 10

/** Shows a passage of the text next to its photo to correct it. Closing the sheet keeps the changes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareSheet(
    place: BlockPlace,
    load: suspend (BlockPlace) -> Comparison?,
    onSave: (Comparison, parts: List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var comparison by remember { mutableStateOf<Comparison?>(null) }
    var editedParts by rememberSaveable { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(place) { load(place)?.let { comparison = it } ?: onDismiss() }

    fun close() {
        comparison?.let { loaded -> editedParts?.takeIf { it != loaded.texts }?.let { onSave(loaded, it) } }
        onDismiss()
    }

    ModalBottomSheet(onDismissRequest = ::close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.compare), style = MaterialTheme.typography.titleLarge)
            comparison?.let { loaded ->
                PartFields(loaded, editedParts ?: loaded.texts, onChange = { editedParts = it })
            } ?: LinearProgressIndicator(Modifier.fillMaxWidth())
            Button(onClick = ::close, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.done)) }
        }
    }
}

/** Every part of the text with its piece of the photo: above a paragraph, and next to the cells of a table row. */
@Composable
private fun PartFields(comparison: Comparison, texts: List<String>, onChange: (List<String>) -> Unit) {
    texts.forEachIndexed { index, text ->
        val field = @Composable { modifier: Modifier ->
            OutlinedTextField(
                value = text,
                onValueChange = { new -> onChange(texts.mapIndexed { i, old -> if (i == index) new else old }) },
                modifier = modifier,
                maxLines = MAX_LINES,
            )
        }
        if (comparison.block.isRow) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                PhotoStrip(comparison, index, Modifier.weight(1f))
                field(Modifier.weight(1f))
            }
        } else {
            PhotoStrip(comparison, index, Modifier.fillMaxWidth())
            field(Modifier.fillMaxWidth())
        }
    }
}
