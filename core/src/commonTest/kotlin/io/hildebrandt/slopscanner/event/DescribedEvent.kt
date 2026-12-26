package io.hildebrandt.slopscanner.event

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

internal fun day(year: Int, month: Int, day: Int) = LocalDate(year, month, day)

internal fun time(hour: Int, minute: Int = 0) = LocalTime(hour, minute)

/** The first day, the time if there is one, and the title. */
internal fun Event.describe(): String = listOfNotNull(firstDay, startTime, title).joinToString(" ")
