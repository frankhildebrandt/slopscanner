package io.hildebrandt.slopscanner.export

import android.content.Intent
import android.provider.CalendarContract
import android.provider.CalendarContract.Events
import io.hildebrandt.slopscanner.event.Event
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** Asks the calendar app for its form for a new event, filled in with [event]. Nothing is saved before the user does so there. */
fun createCalendarIntent(event: Event): Intent {
    val inset = event.insetFromMidnight
    return Intent(Intent.ACTION_INSERT, Events.CONTENT_URI)
        .putExtra(Events.TITLE, event.title)
        .putExtra(Events.DESCRIPTION, event.note)
        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, event.isAllDay)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, (event.startsAt + inset).toEpochMilliseconds())
        .apply {
            event.place?.let { putExtra(Events.EVENT_LOCATION, it) }
            event.endsAt?.let { putExtra(CalendarContract.EXTRA_EVENT_END_TIME, (it - inset).toEpochMilliseconds()) }
        }
}

/**
 * Whole days are handed over from noon to noon. Calendar apps only take the day from it, but disagree on whether midnight
 * is meant in UTC and whether it still belongs to the event. Noon falls on the same day for all of them.
 */
private val Event.insetFromMidnight: Duration get() = if (isAllDay) 12.hours else Duration.ZERO
