package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.document.renderPage
import io.hildebrandt.slopscanner.session.DocumentPage

/** The formatted text of the page at [index], with the offer to read it again if it is probably wrong. Unless [isIdle], it can only be read. */
@Composable
fun PageText(
    page: DocumentPage,
    index: Int,
    isIdle: Boolean,
    onCompare: (BlockPlace) -> Unit,
    onReadAccurately: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hint = stringResource(R.string.compare_hint)
    val html = remember(page.markdown, index, hint) { renderPage(page.markdown, index, hint) }
    Column(modifier) {
        if (page.isUncertain && isIdle) AccurateSuggestion(onReadAccurately)
        if (page.markdown.isBlank() && !page.isUncertain) {
            Text(stringResource(R.string.no_text), Modifier.padding(24.dp))
        } else {
            HtmlView(html, Modifier.fillMaxSize(), onBlock = { if (isIdle) onCompare(it) })
        }
    }
}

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
