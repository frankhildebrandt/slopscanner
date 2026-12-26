package io.hildebrandt.slopscanner.event

import kotlinx.datetime.LocalTime

private const val CLOCK = """([01]?\d|2[0-4])(?:([:.])([0-5]\d))?"""
private const val UNIT = """(?:\s?(uhr|h|hrs|[ap]\.?\s?m)(?![\p{L}\d])\.?)?"""
private val TIME = Regex(
    """(?<![\d.,:/-])(a las? )?$CLOCK$UNIT(?:\s?(?:-|–|—|bis|to|until|till|a|hasta)\s?(?:las )?$CLOCK$UNIT)?(?!\d|[.,:]\d|\s?[€$£%])""",
    RegexOption.IGNORE_CASE,
)
private const val NOON = 12
private const val HOURS = 24

/** A time and its [place] in a line. The [end] is null if it is not given. */
internal class FoundTime(val start: LocalTime, val end: LocalTime?, val place: IntRange)

/** Finds the times in a [line]. A number on its own is not one, and neither is a duration in hours. */
internal fun findTimes(line: String): List<FoundTime> = TIME.findAll(line).mapNotNull(::toTime).toList()

private fun toTime(match: MatchResult): FoundTime? {
    val (lead, hour, separator, minute, unit, endHour, endSeparator, endMinute, endUnit) = match.destructured
    val end = if (endHour.isEmpty()) null else WrittenTime(endHour, endSeparator, endMinute, endUnit)
    val start = WrittenTime(hour, separator, minute, unit)
    val hasEnd = end != null && (end.isCertain || start.isCertain && end.minute.isNotEmpty())
    val sharesUnit = hasEnd && unit.isEmpty() && endUnit.isNotEmpty()
    if (lead.isEmpty() && !start.isCertain && !sharesUnit) return null
    val place = if (hasEnd || end == null) match.range else match.range.first..<match.range.first + match.value.lastIndexOf(endHour)
    return FoundTime(if (sharesUnit) start.copy(unit = endUnit).before(end) else start.toLocalTime(), end?.takeIf { hasEnd }?.toLocalTime(), place)
}

private data class WrittenTime(val hour: String, val separator: String, val minute: String, val unit: String) {
    private val half: Char? get() = unit.firstOrNull()?.lowercaseChar()?.takeIf { it == 'a' || it == 'p' }

    /** Without a unit, 19.30 can also be a price, and "2 h" is a duration. */
    val isCertain: Boolean get() = when (unit.lowercase()) {
        "" -> separator == ":"
        "h" -> minute.isNotEmpty()
        else -> true
    }

    fun toLocalTime(): LocalTime {
        val hours = if (half == null) hour.toInt() else hour.toInt() % NOON + if (half == 'p') NOON else 0
        return LocalTime(hours % HOURS, minute.toIntOrNull() ?: 0)
    }

    /** In "10 - 2 pm" the first time is in the morning. */
    fun before(end: WrittenTime?): LocalTime {
        val time = toLocalTime()
        return if (half == 'p' && end != null && time > end.toLocalTime()) copy(unit = "am").toLocalTime() else time
    }
}
