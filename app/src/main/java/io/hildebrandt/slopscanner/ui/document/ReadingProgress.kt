package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R

/** Tells which page is being read. The display stays on, because the language model takes a while. */
@Composable
fun ReadingProgress(activity: Activity, pageCount: Int) {
    when (activity) {
        Activity.Idle -> Unit
        is Activity.ReadingFast -> Progress(R.string.reading_fast, activity.page, pageCount, text = "")
        is Activity.ReadingAccurately -> Progress(
            label = if (activity.text.isEmpty()) R.string.starting_model else R.string.reading_accurately,
            page = activity.page,
            pageCount = pageCount,
            text = activity.text,
        )
    }
}

/** Shows the text as it is being written and follows its end. */
@Composable
private fun Progress(@StringRes label: Int, page: Int, pageCount: Int, text: String) {
    val scroll = rememberScrollState()
    LaunchedEffect(text) { scroll.scrollTo(scroll.maxValue) }
    Column(Modifier.fillMaxSize().keepScreenOn().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
        if (pageCount > 1) Text(stringResource(R.string.page_of, page + 1, pageCount))
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(text, Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll))
    }
}
