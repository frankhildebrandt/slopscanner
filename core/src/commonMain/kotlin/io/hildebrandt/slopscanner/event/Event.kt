package io.hildebrandt.slopscanner.event

import io.hildebrandt.slopscanner.finding.PinNumbers
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant

/**
 * Something that takes place or is due. It takes the whole day if there is no [startTime], and longer if the [lastDay]
 * is a later one. The [note] is the text it was found in.
 */
data class Event(
    val title: String,
    val firstDay: LocalDate,
    val lastDay: LocalDate = firstDay,
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val place: String? = null,
    val note: String = title,
) {
    val isAllDay: Boolean get() = startTime == null

    /** The beginning by the clock of this device. */
    val startsAt: Instant get() = firstDay.at(startTime ?: MIDNIGHT)

    /** The end by the clock of this device, which is midnight after the last whole day. Null if only the beginning is known. */
    val endsAt: Instant?
        get() = when {
            startTime == null -> lastDay.next().at(MIDNIGHT)
            endTime == null -> if (lastDay > firstDay) lastDay.at(startTime) else null
            firstDay == lastDay && endTime <= startTime -> lastDay.next().at(endTime)
            else -> lastDay.at(endTime)
        }
}

/** All three fields go to the calendar, including notes that are not shown in the event list. */
internal fun Event.withoutPins(pins: PinNumbers): Event =
    copy(title = pins.hideIn(title), place = place?.let(pins::hideIn), note = pins.hideIn(note))

private val MIDNIGHT = LocalTime(0, 0)

private fun LocalDate.next(): LocalDate = plus(1, DateTimeUnit.DAY)

private fun LocalDate.at(time: LocalTime): Instant = atTime(time).toInstant(TimeZoneContext.System.currentTimeZone(), TransitionHandler.FIND_EARLIEST_VALID_TIME)
