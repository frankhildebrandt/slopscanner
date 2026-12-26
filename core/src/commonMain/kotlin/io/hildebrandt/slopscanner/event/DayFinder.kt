package io.hildebrandt.slopscanner.event

import io.hildebrandt.slopscanner.document.WEEKDAY
import io.hildebrandt.slopscanner.document.WrittenDate
import io.hildebrandt.slopscanner.document.findWrittenDates
import io.hildebrandt.slopscanner.document.isMonthFirst
import io.hildebrandt.slopscanner.document.localDate
import io.hildebrandt.slopscanner.document.weekdayOf
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

private const val CENTURY = 2000
private const val ARTICLE = """(?:(?:den|dem|der|the|el|on|am)\s+)?"""
private const val TO = """\s*(?:[–—/-]|(?:bis|to|until|al?|hasta)(?!\p{L}))\s*(?:zum\s+|el\s+)?"""

private val WEEKDAY_BEFORE = Regex("""(?<!\p{L})($WEEKDAY)[.,]*\s*$ARTICLE$""", RegexOption.IGNORE_CASE)
private val WEEKDAY_AFTER = Regex("""^[\s(,]*($WEEKDAY)""", RegexOption.IGNORE_CASE)

/** What connects the first and the last day of a longer event. */
private val RANGE = Regex("""$TO(?:$WEEKDAY[.,]*\s*)?$ARTICLE""", RegexOption.IGNORE_CASE)

/** The first day if it shares its month with the last one, as in "14. – 16. August". */
private val FIRST_DAY = Regex("""(?<![\d:.,])(\d{1,2})\.?$TO(?:$WEEKDAY[.,]*\s*)?$""", RegexOption.IGNORE_CASE)

/** A year that is not part of a date, as in the heading of a calendar. School years have two. */
private val YEAR = Regex("""(?<![\d.,/-])(20\d\d)(?:\s?[/–-]\s?(?:20)?(\d\d))?(?![\d.,]?\d)""")

/** One or more days in a row and their [place] in a line. */
internal class FoundDays(val first: LocalDate, val last: LocalDate, val place: IntRange)

/** Finds the days that are meant in the [lines] of a document that was scanned on the day [scannedOn]. */
internal class DayFinder(lines: List<String>, private val scannedOn: LocalDate) {
    private val isMonthFirst = isMonthFirst(lines)

    /** Years that have passed are left out, because they only tell how old something is. */
    private val years: List<Int> = lines.flatMap(::yearsIn).filter { it >= scannedOn.year }.distinct().sorted()

    fun yearsIn(line: String): List<Int> = YEAR.findAll(line).flatMap { it.years() }.toList()

    /** Null if there is no such day. */
    fun dayOf(year: Int?, month: Int, day: Int, weekday: DayOfWeek? = null): LocalDate? =
        if (year == null) nextDay(month, day, weekday) else localDate(year, month, day)

    fun find(line: String): List<FoundDays> {
        val dates = findWrittenDates(line, isMonthFirst)
        val found = mutableListOf<FoundDays>()
        var index = 0
        while (index < dates.size) {
            val first = dates[index]
            val last = dates.getOrNull(index + 1)?.takeIf { RANGE.matches(line.substring(first.place.last + 1, it.place.first)) } ?: first
            find(line, first, last)?.let(found::add)
            index += if (last === first) 1 else 2
        }
        return found
    }

    private fun find(line: String, first: WrittenDate, last: WrittenDate): FoundDays? {
        val lastDay = dayOf(last.year, last.month, last.day, line.weekdayAt(last)) ?: return null
        val shared = if (first === last) FIRST_DAY.find(line.substring(0, first.place.first)) else null
        val firstDay = when {
            first !== last -> localDate(first.year ?: if (first.month > last.month) lastDay.year - 1 else lastDay.year, first.month, first.day)
            shared != null -> localDate(lastDay.year, lastDay.month.number, shared.groupValues[1].toInt())
            else -> lastDay
        }?.takeIf { it <= lastDay } ?: lastDay
        return FoundDays(firstDay, lastDay, (shared?.range?.first ?: first.place.first)..last.place.last)
    }

    /**
     * The day that is most likely meant if the year is missing: the next one after the scan, if possible in a year that is
     * named anywhere and on the right [weekday].
     */
    private fun nextDay(month: Int, day: Int, weekday: DayOfWeek?): LocalDate? {
        val named = years.mapNotNull { localDate(it, month, day) }
        val next = listOf(scannedOn.year, scannedOn.year + 1).mapNotNull { localDate(it, month, day) }
        val fitting = (named + next).filter { it.dayOfWeek == weekday }
        return fitting.ifEmpty { named }.ifEmpty { next }.let { days -> days.find { it >= scannedOn } ?: days.lastOrNull() }
    }
}

private fun String.weekdayAt(date: WrittenDate): DayOfWeek? =
    (WEEKDAY_BEFORE.find(substring(0, date.place.first)) ?: WEEKDAY_AFTER.find(substring(date.place.last + 1)))?.let { weekdayOf(it.groupValues[1]) }

private fun MatchResult.years(): List<Int> =
    listOfNotNull(groupValues[1].toInt(), groupValues[2].toIntOrNull()?.let { CENTURY + it })
