package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import io.hildebrandt.slopscanner.document.renderText
import io.hildebrandt.slopscanner.model.ModelState
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState

/**
 * What the document is about. The language model starts to write as soon as the user comes here for the first time.
 * If that fails or is stopped, it only tries again when asked to.
 */
@Composable
fun DocumentSummary(
    state: DocumentState,
    modelState: ModelState,
    onSummarize: (language: String) -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
) {
    val activity = state.activity
    val summary = state.summary
    val language = stringResource(R.string.prompt_language)
    val canStart = state.isIdle && summary == null && state.markdown.isNotBlank() && modelState == ModelState.Ready
    var hasStarted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(canStart) {
        if (canStart && !hasStarted) {
            hasStarted = true
            onSummarize(language)
        }
    }
    when {
        activity is Activity.Summarizing -> GrowingText(activity.progress.text, Modifier.fillMaxSize())
        summary != null -> WrittenSummary(summary.markdown, canRenew = state.isIdle && state.isSummaryOutdated(language)) { onSummarize(language) }
        !state.isIdle -> Unit
        state.markdown.isBlank() -> Text(stringResource(R.string.no_text), Modifier.padding(24.dp))
        modelState != ModelState.Ready -> Column(Modifier.padding(24.dp), Arrangement.spacedBy(16.dp)) {
            ModelDownload(modelState, onDownload, onCancelDownload)
        }
        hasStarted -> Button({ onSummarize(language) }, Modifier.fillMaxWidth().padding(24.dp)) { Text(stringResource(R.string.summarize)) }
    }
}

@Composable
private fun WrittenSummary(markdown: String, canRenew: Boolean, onRenew: () -> Unit) {
    val html = remember(markdown) { renderText(markdown) }
    Column(Modifier.fillMaxSize()) {
        if (canRenew) OutdatedNote(onRenew)
        HtmlView(html, Modifier.fillMaxSize())
    }
}

/** Offers a new summary, because the text or the language of the app is not the same any more. */
@Composable
private fun OutdatedNote(onRenew: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(16.dp)) {
        Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 4.dp)) {
            Text(stringResource(R.string.summary_outdated))
            TextButton(onClick = onRenew, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.summarize_again)) }
        }
    }
}
