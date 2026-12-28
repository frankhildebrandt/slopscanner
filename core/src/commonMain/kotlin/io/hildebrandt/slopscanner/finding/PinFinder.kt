package io.hildebrandt.slopscanner.finding

private const val PIN = """pin(?:[ -]?(?:codes?|nummer|nr\.?|number))?"""
private const val GERMAN_DOOR = """(?:haus|zimmer)?t[üu]r|haus|zimmer|eingangs?|zugangs|zutritts|schlüssel|tor|schließ"""
private const val ENGLISH_DOOR = """(?:front |room )?door|access|room|entry|entrance|gate|lock|key(?:pad)?|building"""
private const val SPANISH_DOOR = """(?:c[óo]digo|clave)(?: de)?(?: la)? (?:acceso|entrada|puerta|habitaci[óo]n)"""

/** What stands in front of a number that opens something. */
private const val LABEL = """(?:$PIN|(?:$GERMAN_DOOR|$ENGLISH_DOOR)[ -]?(?:pin[ -]?)?code|$SPANISH_DOOR|code|c[óo]digo|clave)"""

/** What a code is for, like "for room 204:", so that the number of the room is not taken for it. */
private const val PURPOSE = """(?: (?:für|fuer|for|para|de)\b[^\n\t|:]{1,40}(?=:))?"""

/** Looks behind only where a label begins, because that is slow on iOS. */
private const val INTRO = """(?=$LABEL)(?<![\p{L}\d])$LABEL$PURPOSE(?:\s*(?:lautet|ist|is|es)(?!\p{L}))?"""

private const val KEY_STAR = '✱'

/** Four to eight digits, maybe written one by one. Some locks want a # or a star with them. */
private const val NUMBER = """(?:\d{4,8}|\d(?: \d){3,7})"""
private const val DIGITS = """[#$KEY_STAR]?$NUMBER(?: ?[#$KEY_STAR])?"""
private val PIN_WITH_LABEL = Regex("""$INTRO[\s:.=–-]{0,6}($DIGITS)(?![\d\p{L}]|[.,:/-]\d)""", RegexOption.IGNORE_CASE)

/** A pasted query may have a different number format than a key card. Even a partial PIN is private. */
private val PIN_IN_PLACE = Regex("""$INTRO[\s:.=–—#*|$KEY_STAR-]*\d[\d -]*""", RegexOption.IGNORE_CASE)

/** What stands in front of codes that open no door. */
private val OTHER_CODE = Regex(
    """(?:w-?lan|wi-?fi|internet|post|zip|postal|buchungs?|booking|reserv\p{L}*|promo|gutschein|voucher|rabatt|discount)[ -]?$""",
    RegexOption.IGNORE_CASE,
)
private val SINGLE_STAR = Regex("""(?<!\*)\*(?!\*)""")

/** Finds the numbers that open a door or unlock something. A label can stand in front of its number or above it. */
internal fun findPins(markdown: String): List<Finding> {
    val text = markdown.withKeyStars()
    val rows = findPinsIn(rowText(text))
    if ('|' !in text && '\t' !in text) return rows
    // A card can give the entrance code in a sentence and the room PIN below a table heading.
    return (rows + findPinsIn(columnText(text, fenceColumns = true))).distinct()
}

private fun findPinsIn(text: String): List<Finding> = PIN_WITH_LABEL.findAll(text)
    .filterNot { it.isOtherCodeIn(text) }
    .map { Finding(FindingKind.PIN, it.groupValues[1].replace(" ", "").replace(KEY_STAR, '*'), link = null) }
    .toList()

/** "Post code" is a postal code. "Hotel Post PIN" still introduces a PIN. */
private fun MatchResult.isOtherCodeIn(text: String): Boolean =
    value.startsWith("code", ignoreCase = true) && OTHER_CODE.containsMatchIn(text.substring(0, range.first).substringAfterLast('\n'))

internal fun String.containsLabelledPin(): Boolean = PIN_IN_PLACE.findAll(this).any { !it.isOtherCodeIn(this) }

/** A hotel name can share a line with a PIN. Keep the two sides separate. */
internal fun String.withoutLabelledPins(): String = PIN_IN_PLACE.replace(this) { if (it.isOtherCodeIn(this)) it.value else "|" }

/** A PIN may have lost its label, spaces or key symbols on the way from the card to another app. */
internal class PinNumbers(findings: List<Finding>) {
    // A known PIN can be pasted as 47-11, 47 11 or 4 7 1 1. Do not mask part of a longer postal code.
    private val pattern = findings.filter { it.kind == FindingKind.PIN }
        .map { it.text.filter(Char::isDigit) }.filter { it.isNotEmpty() }.distinct().sortedByDescending { it.length }
        .takeIf { it.isNotEmpty() }?.let { pins ->
            val choices = pins.joinToString("|") { it.toList().joinToString("""[\p{Zs}\p{Pd}]?""") }
            Regex("""(?<!\d)(?:$choices)(?!\d)""")
        }

    fun contains(text: String): Boolean = pattern?.containsMatchIn(text) == true

    fun hideIn(text: String): String = pattern?.replace(text, "••••") ?: text
}

/** The rows of tables are fenced, because what stands above a cell is not in the row before it. */
private fun rowText(markdown: String): String = textLines(markdown).joinToString("\n") { if ('\t' in it) "|$it|" else it }

/** Formatting takes stars in pairs, so one on its own is a key to press. */
private fun String.withKeyStars(): String = lines().joinToString("\n") { line ->
    val text = line.replace("\\*", KEY_STAR.toString())
    if (SINGLE_STAR.findAll(text).count() == 1) text.replace(SINGLE_STAR, KEY_STAR.toString()) else text
}
