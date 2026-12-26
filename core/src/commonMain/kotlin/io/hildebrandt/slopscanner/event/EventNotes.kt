package io.hildebrandt.slopscanner.event

import io.hildebrandt.slopscanner.document.shortenedTo
import io.hildebrandt.slopscanner.finding.textLines
import io.hildebrandt.slopscanner.summary.fingerprintOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

private const val MAX_TITLE_LENGTH = 80
private const val FIELDS = 6
private const val HOURS_ON_A_CLOCK = 12
private val NUMBER = Regex("""\d+""")

/** What the language model has written about the events in a text, one per [lines]. The [source] identifies the text. */
data class EventNotes(val lines: String, val source: String) {
    fun isOf(text: String): Boolean = source == fingerprintOf(text)

    companion object {
        fun of(text: String, lines: String) = EventNotes(lines, fingerprintOf(text))
    }
}

/**
 * Reads the events in the [notes] about a text. The language model can make mistakes, so a day that is not in the
 * [markdown] is left out, and so is a time.
 */
internal fun readEvents(notes: EventNotes, markdown: String, scannedAt: LocalDateTime): List<Event> {
    val evidence = Evidence(markdown, scannedAt.date)
    return notes.lines.lines().mapNotNull { readEvent(it, evidence) }.filter { it.isAfter(scannedAt) }.distinct()
}

/** Adds the events of the [others] that are not among these. The same day is enough if one of both has no time. */
internal fun List<Event>.with(others: List<Event>): List<Event> = (this + others.filter { other ->
    none { it.firstDay == other.firstDay && (it.startTime == null || other.startTime == null || it.startTime == other.startTime) }
}).inOrder()

/** Null if the [line] has another form or if the text knows nothing of that day. */
private fun readEvent(line: String, evidence: Evidence): Event? {
    val fields = line.trim().trim('|').split('|').map { it.trim() }
    if (fields.size != FIELDS) return null
    val (first, last, start, end, title) = fields
    val firstDay = dayOf(first)?.let(evidence::find) ?: return null
    if (title.isUnknown()) return null
    val startTime = timeOf(start)?.takeIf(evidence::has)
    return Event(
        title = title.shortenedTo(MAX_TITLE_LENGTH),
        firstDay = firstDay,
        lastDay = dayOf(last)?.let(evidence::find)?.takeIf { it > firstDay } ?: firstDay,
        startTime = startTime,
        endTime = timeOf(end)?.takeIf { startTime != null && it != startTime && evidence.has(it) },
        place = fields.last().takeUnless { it.isUnknown() },
        note = evidence.lineOf(firstDay) ?: title,
    )
}

private fun String.isUnknown(): Boolean = none { it.isLetterOrDigit() }

private fun dayOf(text: String): LocalDate? = LocalDate.Formats.ISO.parseOrNull(text)

private fun timeOf(text: String): LocalTime? = LocalTime.Formats.ISO.parseOrNull(text)

/** What the text itself says about days and times. */
private class Evidence(markdown: String, scannedOn: LocalDate) {
    private val rows = textLines(markdown)
    private val lines = rows.flatMap(::sentencesOf)
    private val finder = DayFinder(lines, scannedOn)
    private val lineOfDay = findCalendarEntries(rows, finder).associate { it.day to it.text } +
        lines.flatMap { line -> finder.find(line).flatMap { listOf(it.first to line, it.last to line) } }
    private val numbers = lines.flatMap { line -> NUMBER.findAll(line).mapNotNull { it.value.toIntOrNull() } }.toSet()

    /** The [day] as it is written, which can be in another year than the language model believes. */
    fun find(day: LocalDate): LocalDate? = lineOfDay.keys.let { days ->
        days.find { it == day } ?: days.find { it.month == day.month && it.day == day.day }
    }

    /** Whether the hour is anywhere, no matter if the clock has 12 or 24 of them. */
    fun has(time: LocalTime): Boolean = time.hour in numbers || time.hour % HOURS_ON_A_CLOCK in numbers

    fun lineOf(day: LocalDate): String? = lineOfDay[day]?.withoutTabs()
}
