package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.session.Activity

/** Tells what is being done with which page. An import has a view of its own. The display stays on, because the language model takes a while. */
@Composable
fun ActivityBar(activity: Activity, pageCount: Int) {
    if (activity == Activity.Idle || activity is Activity.Importing || pageCount == 0) return
    Column(
        Modifier.fillMaxWidth().keepScreenOn().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(messageOf(activity, pageCount), style = MaterialTheme.typography.labelLarge)
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
private fun messageOf(activity: Activity, pageCount: Int): String = when (activity) {
    Activity.Idle, is Activity.Importing -> ""
    is Activity.ReadingFast -> withPage(R.string.reading_fast, activity.page, pageCount)
    is Activity.CreatingPdf -> withPage(R.string.creating_pdf, activity.page, pageCount)
    is Activity.ReadingAccurately -> withPage(
        if (activity.text.isEmpty()) R.string.starting_model else R.string.reading_accurately,
        activity.page,
        pageCount,
    )
}

@Composable
private fun withPage(message: Int, page: Int, pageCount: Int): String {
    val text = stringResource(message)
    return if (pageCount == 1) text else "$text · " + stringResource(R.string.page_of, page + 1, pageCount)
}
