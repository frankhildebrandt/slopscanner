package io.hildebrandt.slopscanner.event

import io.hildebrandt.slopscanner.document.WEEKDAY
import io.hildebrandt.slopscanner.document.shortenedTo
import io.hildebrandt.slopscanner.finding.textLines
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime

private const val MAX_TITLE_LENGTH = 80
private const val LINES_BELOW = 3

private val DEADLINE = Regex(
    """(?<!\p{L})(?:bis|spätestens|vor|fällig|until|by|before|due|hasta|antes)(?!\p{L})(?:\s+(?:spätestens|zum|am|dem|on|del?|el))*[\s:]*(?:$WEEKDAY[.,]*\s*)?(?:den\s+)?$""",
    RegexOption.IGNORE_CASE,
)
private val PLACE = Regex(
    """^(?:wo|ort|treffpunkt|veranstaltungsort|where|location|venue|place|d[óo]nde|lugar)\s*[:\t]\s*(\S.*)""", RegexOption.IGNORE_CASE,
)

/** When something else than the event itself starts. */
private val OTHER_TIME = Regex("""(?:einlass|doors(?: open)?|apertura(?: de puertas)?)(?:\s+(?:ab|um|at))?[\s:]*$""", RegexOption.IGNORE_CASE)
private val OPENING_HOURS = Regex("""zeiten|opening hours|open from|horario""", RegexOption.IGNORE_CASE)

/** A line with [days] in it and up to three lines [below] that have none. */
private class DatedLine(val text: String, val days: List<FoundDays>, val below: List<String>) {
    private val times = findTimes(text.without(days.map { it.place }))

    /** Null if there is nothing but dates and times. */
    val otherText: String? = textBesides(text, days.map { it.place } + times.map { it.place })

    val isDeadline: Boolean = DEADLINE.containsMatchIn(text.substring(0, days.first().place.first))

    /** Lines with nothing but a date are followed by what happens then. */
    val textBelow: String? by lazy { below.firstNotNullOfOrNull { line -> textBesides(line, findTimes(line).map { it.place }) } }

    /** The first time behind the [day], or else any in the line. If there is none, the [lines] are searched. */
    fun timeOf(day: FoundDays, lines: List<String>): FoundTime? {
        val next = days.firstOrNull { it.place.first > day.place.last }?.place?.first ?: text.length
        return times.filter { it.place.first in day.place.last..<next }.mainOne(text)
            ?: times.mainOne(text)
            ?: lines.filterNot { OPENING_HOURS.containsMatchIn(it) }.firstNotNullOfOrNull { findTimes(it).mainOne(it) }
    }
}

/**
 * Finds what takes place or is due after the document was scanned at [scannedAt]. A single event is called like the
 * document, which has a [title]. A list has a name for each.
 */
internal fun findEvents(markdown: String, title: String?, scannedAt: LocalDateTime): List<Event> {
    val lines = textLines(markdown).flatMap(::sentencesOf)
    val finder = DayFinder(lines, scannedAt.date)
    val days = lines.map(finder::find)
    val dated = lines.indices.filter { days[it].isNotEmpty() }.map { index ->
        val below = (index + 1..minOf(index + LINES_BELOW, lines.lastIndex)).takeWhile { days[it].isEmpty() }
        DatedLine(lines[index], days[index], below.map(lines::get))
    }
    val isList = dated.filterNot { it.isDeadline }.flatMap { it.days }.filter { it.last >= scannedAt.date }.distinctBy { it.first }.size > 1
    val place = if (isList) null else lines.firstNotNullOfOrNull { PLACE.find(it) }?.groupValues?.get(1)?.withoutTabs()
    val entries = findCalendarEntries(textLines(markdown), finder).map { it.toEvent() }
    return (dated.flatMap { it.toEvents(title, isList, place) } + entries).filter { it.isAfter(scannedAt) }.withoutRepetitions()
}

private fun DatedLine.toEvents(documentTitle: String?, isList: Boolean, place: String?): List<Event> {
    val title = when {
        isDeadline -> text.withoutTabs()
        isList -> otherText ?: textBelow ?: documentTitle
        else -> documentTitle ?: otherText ?: textBelow
    } ?: text
    val searched = if (isDeadline || isList && otherText != null) emptyList() else below
    return days.map { day ->
        val time = timeOf(day, searched)
        Event(
            title.shortenedTo(MAX_TITLE_LENGTH), day.first, day.last, time?.start, time?.end, place.takeUnless { isDeadline },
            note = (listOf(text) + searched).joinToString("\n") { it.withoutTabs() },
        )
    }
}

private fun CalendarEntry.toEvent(): Event {
    val time = findTimes(text).mainOne(text)
    val title = textBesides(text, listOfNotNull(time?.place)) ?: text
    return Event(title.shortenedTo(MAX_TITLE_LENGTH), day, startTime = time?.start, endTime = time?.end, note = text)
}

/** On the day of the scan, only what has yet to begin is left. A letter or a receipt of that day is no event. */
internal fun Event.isAfter(scannedAt: LocalDateTime): Boolean =
    if (startTime == null) lastDay > scannedAt.date else lastDay.atTime(startTime) > scannedAt

/** If an event is mentioned several times, the one with a time counts. */
private fun List<Event>.withoutRepetitions(): List<Event> = distinctBy { Triple(it.firstDay, it.startTime, it.title) }
    .let { events -> events.filterNot { it.startTime == null && events.any { other -> other.isSameButTimed(it) } } }
    .inOrder()

private fun Event.isSameButTimed(other: Event): Boolean = startTime != null && title == other.title && firstDay == other.firstDay

internal fun List<Event>.inOrder(): List<Event> = sortedWith(compareBy({ it.firstDay }, { it.startTime }))

private fun List<FoundTime>.mainOne(line: String): FoundTime? =
    find { !OTHER_TIME.containsMatchIn(line.substring(0, it.place.first)) } ?: firstOrNull()

private fun String.without(places: List<IntRange>): String =
    StringBuilder(this).also { text -> places.forEach { place -> place.forEach { text[it] = ' ' } } }.toString()
