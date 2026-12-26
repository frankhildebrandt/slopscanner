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
import io.hildebrandt.slopscanner.summary.WritingProgress

/** Tells what is being done with which page or part. An import has a view of its own. The display stays on, because the language model takes a while. */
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
    is Activity.ReadingFast -> withPlace(R.string.reading_fast, R.string.page_of, activity.page, pageCount)
    is Activity.CreatingPdf -> withPlace(R.string.creating_pdf, R.string.page_of, activity.page, pageCount)
    is Activity.ReadingAccurately -> withPlace(
        if (activity.text.isEmpty()) R.string.starting_model else R.string.reading_accurately,
        R.string.page_of,
        activity.page,
        pageCount,
    )
    is Activity.Summarizing -> messageOf(activity.progress, R.string.summarizing)
    is Activity.Answering -> messageOf(activity.progress, R.string.answering)
    is Activity.FindingEvents -> messageOf(activity.progress, R.string.finding_events)
}

/** The [message] only applies once the language model has begun to write. */
@Composable
private fun messageOf(progress: WritingProgress, message: Int): String = withPlace(
    if (progress.text.isEmpty()) R.string.starting_model else message,
    R.string.part_of,
    progress.part,
    progress.partCount,
)

/** Adds to the [message] which page or part it is about, unless there is only one. */
@Composable
private fun withPlace(message: Int, place: Int, index: Int, count: Int): String {
    val text = stringResource(message)
    return if (count == 1) text else "$text · " + stringResource(place, index + 1, count)
}
