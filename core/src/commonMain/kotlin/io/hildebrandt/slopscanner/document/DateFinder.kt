package io.hildebrandt.slopscanner.document

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private const val ORDINAL = """(?:\.|st|nd|rd|th|º)?"""

private val YEAR_FIRST = Regex("""(?<!\d)(\d{4})-(\d{2})-(\d{2})""")

/** Only the four digits of a year may stand apart. Two behind a space can be anything, like the time in "14.03. 19 Uhr". */
private val DAY_FIRST = Regex("""(?<![\d.,/])(?<!\d-)(\d{1,2})\s?([./-])\s?(\d{1,2})\s?\2(?:\s?(\d{4})|(\d{2}))(?!\d)""")
private val NAMED_AFTER_DAY = Regex("""(?<!\d)(\d{1,2})$ORDINAL\s+(?:de\s+|of\s+)?(\p{L}{3,10})(?!\p{L})\.?,?(?:\s+(?:de\s+)?(\d{4})(?!\d))?""", RegexOption.IGNORE_CASE)
private val NAMED_BEFORE_DAY = Regex("""(?<!\p{L})(\p{L}{3,10})\.?\s+(\d{1,2})(?:st|nd|rd|th)?(?!\d),?\s+(\d{4})(?!\d)""")

private const val ENGLISH_MONTH =
    "jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sept?(?:ember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?"

/** Only in English the month comes first. In German, a number behind it means something else, most likely the time. */
private val NAMED_BEFORE_DAY_WITHOUT_YEAR =
    Regex("""(?<!\p{L})($ENGLISH_MONTH)\.?\s+(\d{1,2})(?:st|nd|rd|th)?(?![\d:]|\.\d|\s?(?:uhr|h|[ap]\.?m)(?!\p{L}))""", RegexOption.IGNORE_CASE)
private val DAY_AND_MONTH = Regex("""(?<![\d.,/:])(\d{1,2})(?:\.\s?(\d{1,2})\.|/(\d{1,2}))(?![\d/])""")

/** Without them, a few digits like 3.1. are the number of a section. */
private val BEFORE_A_DATE = Regex(
    """(?<!\p{L})(?:$WEEKDAY[.,]*|am|vom|von|bis|ab|zum|den|der|on|from|to|until|by|el|del|al|hasta)\s*$|[–-]\s*$|(?:(?:an|ab)reise|check-?(?:in|out)|arrival|departure|llegada|salida)[:\s]*$""", RegexOption.IGNORE_CASE,
)
private const val TWO_DIGITS_EACH = 4

private val YEARS = 1950..2099
private const val LEAP_YEAR = 2000
private const val CENTURY = 2000

/** The German, English and Spanish names and their short forms. */
private val MONTHS = listOf(
    "jan(uar|uary)?|jänner|ene(ro)?", "feb(ruar|ruary|rero)?", "märz?|marz|mrz|mar(ch|zo)?", "apr(il)?|abr(il)?", "mai|may(o)?", "jun(i|e|io)?",
    "jul(i|y|io)?", "aug(ust)?|ago(sto)?", "sept?(ember|tember|tiembre)?", "okt(ober)?|oct(ober|ubre)?", "nov(ember|iembre)?",
    "dez(ember)?|dec(ember)?|dic(iembre)?",
).map { Regex(it, RegexOption.IGNORE_CASE) }

private val WORD = Regex("""\p{L}+""")

/** A date and the text in front of it. */
class FoundDate(val date: LocalDate, val label: String)

/** The day it is where the user is. */
internal fun today(): LocalDate = Clock.System.now().toLocalDate()

internal fun Instant.toLocalDate(): LocalDate = toLocalDateTime(TimeZoneContext.System.currentTimeZone()).date

/** A date and its [place] in a line. The [year] is null if it is left out. */
internal class WrittenDate(val year: Int?, val month: Int, val day: Int, val place: IntRange)

/** Finds the dates in a line that have a year. With [isMonthFirst] 7/11/2005 is a day in July. */
fun findDates(line: String, isMonthFirst: Boolean): List<FoundDate> = findWrittenDates(line, isMonthFirst).mapNotNull { written ->
    written.year?.let { FoundDate(LocalDate(it, written.month, written.day), line.substring(0, written.place.first)) }
}

/** Amounts in dollars are the only sign of the American order that can be trusted. */
internal fun isMonthFirst(lines: List<String>): Boolean = lines.any { '$' in it }

/** Finds all dates in a [line] in their order. */
internal fun findWrittenDates(line: String, isMonthFirst: Boolean): List<WrittenDate> {
    fun inOrder(year: Int?, first: String, second: String, place: IntRange) =
        if (isMonthFirst) dateOf(year, first.toInt(), second.toInt(), place) else dateOf(year, second.toInt(), first.toInt(), place)

    return listOf(
        line.find(YEAR_FIRST) { (year, month, day), place -> dateOf(year.toInt(), month.toInt(), day.toInt(), place) },
        line.find(DAY_FIRST) { (first, _, second, year, shortYear), place ->
            inOrder(year.toIntOrNull() ?: (CENTURY + shortYear.toInt()), first, second, place)
        },
        line.find(NAMED_AFTER_DAY) { (day, month, year), place -> dateOf(year.toIntOrNull(), monthOf(month), day.toInt(), place) },
        line.find(NAMED_BEFORE_DAY) { (month, day, year), place -> dateOf(year.toInt(), monthOf(month), day.toInt(), place) },
        line.find(NAMED_BEFORE_DAY_WITHOUT_YEAR) { (month, day), place -> dateOf(null, monthOf(month), day.toInt(), place) },
        line.find(DAY_AND_MONTH) { (first, second, other), place ->
            if (line.hasDateAt(place)) inOrder(null, first, second.ifEmpty { other }, place) else null
        },
    ).fold(emptyList<WrittenDate>()) { found, more -> found + more.filter { new -> found.none { it.place.overlaps(new.place) } } }
        .sortedBy { it.place.first }
}

private fun String.find(pattern: Regex, toDate: (MatchResult.Destructured, IntRange) -> WrittenDate?): List<WrittenDate> =
    pattern.findAll(this).mapNotNull { toDate(it.destructured, it.range) }.toList()

/** Whether two numbers without a year are more than the number of a section or a fraction. */
private fun String.hasDateAt(place: IntRange): Boolean {
    val text = substring(place)
    return '/' !in text && text.count { it.isDigit() } == TWO_DIGITS_EACH || BEFORE_A_DATE.containsMatchIn(substring(0, place.first))
}

private fun IntRange.overlaps(other: IntRange): Boolean = first <= other.last && other.first <= last

/** The months whose names are anywhere in the [text], counted from 1. */
internal fun monthsNamedIn(text: String): Set<Int> = WORD.findAll(text).map { monthOf(it.value) }.filter { it > 0 }.toSet()

private fun monthOf(name: String): Int = MONTHS.indexOfFirst { it.matches(name) } + 1

private fun dateOf(year: Int?, month: Int, day: Int, place: IntRange): WrittenDate? =
    WrittenDate(year, month, day, place).takeIf { (year == null || year in YEARS) && localDate(year ?: LEAP_YEAR, month, day) != null }

/** Null if there is no such day. */
internal fun localDate(year: Int, month: Int, day: Int): LocalDate? = try {
    LocalDate(year, month, day)
} catch (_: IllegalArgumentException) {
    null
}
