package io.hildebrandt.slopscanner.document

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private const val SEPARATOR = """\s?[./-]\s?"""
private val YEAR_FIRST = Regex("""(?<!\d)(\d{4})-(\d{2})-(\d{2})""")
private val DAY_FIRST = Regex("""(?<![\d.,/-])(\d{1,2})$SEPARATOR(\d{1,2})$SEPARATOR(\d{4}|\d{2})(?!\d)""")
private val NAMED_AFTER_DAY = Regex("""(?<!\d)(\d{1,2})\.?\s+(?:de\s+)?(\p{L}{3,10})\.?,?\s+(?:de\s+)?(\d{4})(?!\d)""")
private val NAMED_BEFORE_DAY = Regex("""(\p{L}{3,10})\.?\s+(\d{1,2}),?\s+(\d{4})(?!\d)""")

private val YEARS = 1950..2099
private const val CENTURY = 2000

/** The beginnings of the German, English and Spanish names. */
private val MONTHS = listOf(
    "jan|ene", "feb", "mär|mar|mrz", "apr|abr", "mai|may", "jun", "jul", "aug|ago", "sep", "okt|oct", "nov", "dez|dec|dic",
).map { Regex("($it).*", RegexOption.IGNORE_CASE) }

/** A date and the text in front of it. */
class FoundDate(val date: LocalDate, val label: String)

/** The day it is where the user is. */
internal fun today(): LocalDate = Clock.System.now().toLocalDate()

internal fun Instant.toLocalDate(): LocalDate = toLocalDateTime(TimeZoneContext.System.currentTimeZone()).date

/** Finds the dates in a line. With [isMonthFirst] 7/11/2005 is a day in July. */
fun findDates(line: String, isMonthFirst: Boolean): List<FoundDate> = listOf(
    line.find(YEAR_FIRST) { (year, month, day) -> dateOf(year.toInt(), month.toInt(), day.toInt()) },
    line.find(DAY_FIRST) { (first, second, year) ->
        if (isMonthFirst) dateOf(year.toInt(), first.toInt(), second.toInt()) else dateOf(year.toInt(), second.toInt(), first.toInt())
    },
    line.find(NAMED_AFTER_DAY) { (day, month, year) -> dateOf(year.toInt(), monthOf(month), day.toInt()) },
    line.find(NAMED_BEFORE_DAY) { (month, day, year) -> dateOf(year.toInt(), monthOf(month), day.toInt()) },
).flatten()

private fun String.find(pattern: Regex, toDate: (MatchResult.Destructured) -> LocalDate?): List<FoundDate> =
    pattern.findAll(this).mapNotNull { match ->
        toDate(match.destructured)?.let { FoundDate(it, substring(0, match.range.first)) }
    }.toList()

internal fun monthOf(name: String): Int = MONTHS.indexOfFirst { it.matches(name) } + 1

internal fun dateOf(year: Int, month: Int, day: Int): LocalDate? = try {
    LocalDate(if (year < 100) CENTURY + year else year, month, day).takeIf { it.year in YEARS }
} catch (_: IllegalArgumentException) {
    null
}
