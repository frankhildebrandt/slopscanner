package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R

/** Offers to read handwriting with the language model. */
@Composable
fun AccurateSuggestion(onAccept: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(16.dp)) {
        Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 4.dp)) {
            Text(stringResource(R.string.suggestion_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.suggestion_description), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onAccept, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.read_accurately))
            }
        }
    }
}
