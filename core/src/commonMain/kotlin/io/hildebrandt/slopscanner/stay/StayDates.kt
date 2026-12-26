package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.document.FoundDate
import io.hildebrandt.slopscanner.document.dateOf
import io.hildebrandt.slopscanner.document.findDates
import io.hildebrandt.slopscanner.document.monthOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.math.abs

/** In front of a year that already belongs to the date. */
private const val NO_YEAR = """(?!\p{L}|[.,]{0,2}\s?(?:de\s)?\d{4}(?!\d))"""

/** Without a year, only what cannot be anything else is a month, because "Markt 14" is an address. */
private const val MONTH =
    """((?:jan(?:uar|uary)?|enero|ene|feb(?:ruar|ruary|rero)?|märz?|mrz|mar(?:ch|zo)?|apr(?:il)?|abr(?:il)?|mai|mayo?|juni?|june|junio|juli?|july|julio|aug(?:ust)?|ago(?:sto)?|sept?(?:ember|iembre)?|o[kc]t(?:ober|ubre)?|nov(?:ember|iembre)?|de[zc](?:ember)?|dic(?:iembre)?))"""

/** Two days of the same month, like 14.–17.03.2026 or 14 – 17 March. */
private val DAY_RANGE = Regex("""(?<![\d.,/-])(\d{1,2})\.?\s?[–-]\s?(\d{1,2})(\.\d{1,2}\.(?:\d{4}|\d{2}(?!\d))?|\.?\s(?:de\s)?\p{L}{3,10}\.?(?:,?\s(?:de\s)?\d{4})?)""")
private val DAY_AND_MONTH = Regex("""(?<![\d.,/-])(\d{1,2})\.(\d{1,2})\.(?!\d{2}(?!\d)|\s?\d{4}(?!\d))""")
private val DAY_AND_NAME = Regex("""(?<!\d)(\d{1,2})\.?\s(?:de\s)?$MONTH$NO_YEAR""", RegexOption.IGNORE_CASE)
private val NAME_AND_DAY = Regex("""(?<!\p{L})$MONTH\.?\s(\d{1,2})(?!\d|[.,]?\s?\d{4}(?!\d)|[.:]\d)""", RegexOption.IGNORE_CASE)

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

/** With the day first, as in Europe, or else with the month first. The time after a day without a year is not taken for one. */
private fun datesIn(line: String, scannedOn: LocalDate): List<FoundDate> {
    val spread = line.replace(DAY_RANGE) { it.groupValues[1] + it.groupValues[3] + " – " + it.groupValues[2] + it.groupValues[3] }
    val near = findDates(spread.replace(DAY_AND_MONTH, " "), isMonthFirst = false).maxOfOrNull { it.date } ?: scannedOn
    val complete = spread
        .replace(DAY_AND_MONTH) { it.withYear(near, day = it.groupValues[1], month = it.groupValues[2].toInt()) }
        .replace(DAY_AND_NAME) { it.withYear(near, day = it.groupValues[1], month = monthOf(it.groupValues[2])) }
        .replace(NAME_AND_DAY) { it.withYear(near, day = it.groupValues[2], month = monthOf(it.groupValues[1])) }
    return findDates(complete, isMonthFirst = false).ifEmpty { findDates(complete, isMonthFirst = true) }
}

/** Writes the date with the year that brings it closest to the day [near] it. */
private fun MatchResult.withYear(near: LocalDate, day: String, month: Int): String =
    (near.year - 1..near.year + 1).mapNotNull { dateOf(it, month, day.toInt()) }.minByOrNull { abs(it.daysUntil(near)) }
        ?.let { "$it " } ?: value
