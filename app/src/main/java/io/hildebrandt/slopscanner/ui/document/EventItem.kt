package io.hildebrandt.slopscanner.ui.document

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.event.Event

private const val DAY = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_WEEKDAY or DateUtils.FORMAT_SHOW_YEAR
private const val SHORT_DAY = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR

/** An [event] with all that is known about it. A tap hands it over to the calendar. */
@Composable
fun EventItem(event: Event, onAdd: () -> Unit) = ListItem(
    headlineContent = { Text(event.title) },
    supportingContent = {
        Column {
            Text(event.formatTime(LocalContext.current))
            event.place?.let { Text(it) }
            Text(stringResource(R.string.add_to_calendar), color = MaterialTheme.colorScheme.primary)
        }
    },
    leadingContent = { Icon(painterResource(R.drawable.ic_event), contentDescription = null) },
    modifier = Modifier.clip(MaterialTheme.shapes.large).clickable(onClick = onAdd),
    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
)

private fun Event.formatTime(context: Context): String {
    val start = startsAt.toEpochMilliseconds()
    val flags = if (isAllDay) DAY else DAY or DateUtils.FORMAT_SHOW_TIME
    return DateUtils.formatDateRange(context, start, endsAt?.toEpochMilliseconds() ?: start, flags)
}

/** The day and the title in a few words. */
fun Event.summary(context: Context): String =
    DateUtils.formatDateTime(context, startsAt.toEpochMilliseconds(), SHORT_DAY) + ": " + title
