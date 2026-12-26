package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.document.FoundDate
import io.hildebrandt.slopscanner.document.WrittenDate
import io.hildebrandt.slopscanner.document.findWrittenDates
import io.hildebrandt.slopscanner.document.localDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.math.abs

/** Two days of the same month, like 14.–17.03.2026 or 14 – 17 March. */
private val DAY_RANGE = Regex("""(?<![\d.,/-])(\d{1,2})\.?\s?[–-]\s?(\d{1,2})(\.\d{1,2}\.(?:\d{4}|\d{2}(?!\d))?|\.?\s(?:de\s)?\p{L}{3,10}\.?(?:,?\s(?:de\s)?\d{4})?)""")
private val END = Regex("""(?:abreise|check-?out|departure|until|through|salida|hasta|(?<!\p{L})(?:bis|to|al)|g[üu]ltig|valid\p{L}*)\W*$""", RegexOption.IGNORE_CASE)

/** The days that a key card names. One of them can be missing, but not both. */
internal class StayDates(val first: LocalDate?, val last: LocalDate?)

/** Finds the days of a stay in [lines]. A date without a year is one close to the day of the scan. Null if there is no date. */
internal fun findStayDates(lines: List<String>, scannedOn: LocalDate): StayDates? {
    val dates = lines.flatMapIndexed { index, line ->
        datesIn(line, scannedOn).map { FoundDate(it.date, it.label.ifBlank { lines.getOrElse(index - 1) { "" } }) }
    }
    val days = dates.map { it.date }.distinct().sorted()
    return when (days.size) {
        0 -> null
        1 -> if (END.containsMatchIn(dates.first().label)) StayDates(null, days.single()) else StayDates(days.single(), null)
        else -> StayDates(days.first(), days.last())
    }
}

/** With the day first, as in Europe, or else with the month first. */
private fun datesIn(line: String, scannedOn: LocalDate): List<FoundDate> {
    val spread = line.replace(DAY_RANGE) { it.groupValues[1] + it.groupValues[3] + " – " + it.groupValues[2] + it.groupValues[3] }
    val dates = findWrittenDates(spread, isMonthFirst = false).ifEmpty { findWrittenDates(spread, isMonthFirst = true) }
    val complete = dates.mapNotNull { date -> date.year?.let { localDate(it, date.month, date.day) } }
    val near = complete.maxOrNull() ?: scannedOn
    return dates.mapNotNull { date -> date.closestTo(near)?.let { FoundDate(it, spread.substring(0, date.place.first)) } }
}

/** If the year is missing, it is the one that brings the date closest to the [other] day. */
private fun WrittenDate.closestTo(other: LocalDate): LocalDate? {
    val years = year?.let(::listOf) ?: (other.year - 1..other.year + 1)
    return years.mapNotNull { localDate(it, month, day) }.minByOrNull { abs(it.daysUntil(other)) }
}
