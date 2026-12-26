package io.hildebrandt.slopscanner.event

import io.hildebrandt.slopscanner.document.WEEKDAY
import io.hildebrandt.slopscanner.document.findWrittenDates
import io.hildebrandt.slopscanner.document.monthsNamedIn
import kotlinx.datetime.LocalDate

private const val MAX_HEADING_LENGTH = 30

/** With fewer days it is no calendar. */
private const val MIN_DAYS = 7
private val DAY = Regex("""^(?:$WEEKDAY[.,]*\s*)?(\d{1,2})(?![\d:]|[.,]\d)\.?\s*(?:$WEEKDAY[.,]*)?(.*)$""", RegexOption.IGNORE_CASE)

/** Something that is written in a calendar at the [day]. */
internal class CalendarEntry(val day: LocalDate, val text: String)

/** The [entries] of a month by the numbers of their [days]. */
private class CalendarMonth(val month: Int, val year: Int?) {
    val days = mutableSetOf<Int>()
    val entries = mutableListOf<Pair<Int, String>>()

    /** Most days are free. In a numbered list, there is something behind every number. */
    val isCalendar: Boolean get() = days.size >= MIN_DAYS && entries.distinctBy { it.first }.size * 2 <= days.size
}

/**
 * Finds what is written at the days of a calendar in the [lines] of a document, in which the month is above the days and
 * the cells of a table are divided by tabs. An entry is behind the number of its day or in a cell below it.
 */
internal fun findCalendarEntries(lines: List<String>, finder: DayFinder): List<CalendarEntry> {
    val months = mutableListOf<CalendarMonth>()
    var above = emptyList<Int?>()
    for (line in lines) {
        val heading = finder.monthIn(line)
        if (heading != null) {
            months += heading
            above = emptyList()
        } else {
            above = months.lastOrNull()?.addRow(line.cells(), above) ?: continue
        }
    }
    return months.filter { it.isCalendar }.flatMap { month ->
        month.entries.mapNotNull { (day, text) -> finder.dayOf(month.year, month.month, day)?.let { CalendarEntry(it, text) } }
    }
}

/** Null if the [line] is more than the name of a month and maybe a year. */
private fun DayFinder.monthIn(line: String): CalendarMonth? =
    monthsNamedIn(line).singleOrNull()?.takeIf { line.length <= MAX_HEADING_LENGTH && findWrittenDates(line, isMonthFirst = false).isEmpty() }
        ?.let { month -> CalendarMonth(month, yearsIn(line).firstOrNull()) }

/** If there is only one day in a row, everything behind it belongs to that day. */
private fun String.cells(): List<String> {
    val cells = split('\t').map { it.trim() }
    return if (cells.count { DAY.matches(it) } == 1) listOf(cells.joinToString(" ").trim()) else cells
}

/** Returns the day of each column, which also counts for the cells below as long as they have no number. */
private fun CalendarMonth.addRow(cells: List<String>, above: List<Int?>): List<Int?> = cells.mapIndexed { column, cell ->
    val match = DAY.find(cell)
    val day = match?.groupValues?.get(1)?.toInt() ?: above.getOrNull(column)
    val text = match?.groupValues?.get(2) ?: cell
    if (match != null && day != null) days += day
    if (day != null && text.hasWords()) entries += day to text.trim()
    day
}
