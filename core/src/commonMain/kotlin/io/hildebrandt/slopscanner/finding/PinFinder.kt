package io.hildebrandt.slopscanner.finding

private const val PIN = """pin(?:[ -]?(?:codes?|nummer|nr\.?|number))?"""
private const val GERMAN_DOOR = """(?:haus|zimmer)?t[üu]r|haus|zimmer|eingangs?|zugangs|zutritts|schlüssel|tor|schließ"""
private const val ENGLISH_DOOR = """(?:front |room )?door|access|room|entry|entrance|gate|lock|key(?:pad)?|building"""
private const val SPANISH_DOOR = """(?:c[óo]digo|clave)(?: de)?(?: la)? (?:acceso|entrada|puerta|habitaci[óo]n)"""

/** What stands in front of a number that opens something. */
private const val LABEL = """(?:$PIN|(?:$GERMAN_DOOR|$ENGLISH_DOOR)[ -]?(?:pin[ -]?)?code|$SPANISH_DOOR|code|c[óo]digo|clave)"""

/** What a code is for, like "for room 204:", so that the number of the room is not taken for it. */
private const val PURPOSE = """(?: (?:für|fuer|for|para|de)\b[^\n\t|:]{1,40}(?=:))?"""
private const val KEY_STAR = '✱'

/** Four to eight digits, maybe written one by one. Some locks want a # or a star with them. */
private const val DIGITS = """[#$KEY_STAR]?(?:\d{4,8}|\d(?: \d){3,7})(?: ?[#$KEY_STAR])?"""
private val PIN_WITH_LABEL = Regex(
    """(?<![\p{L}\d])$LABEL$PURPOSE(?:\s*(?:lautet|ist|is|es)(?!\p{L}))?[\s:.=–-]{0,6}($DIGITS)(?![\d\p{L}]|[.,:/-]\d)""",
    RegexOption.IGNORE_CASE,
)

/** What stands in front of codes that open no door. */
private val OTHER_CODE = Regex(
    """(?:w-?lan|wi-?fi|internet|post|zip|postal|buchungs?|booking|reserv\p{L}*|promo|gutschein|voucher|rabatt|discount)[ -]?$""",
    RegexOption.IGNORE_CASE,
)
private val SINGLE_STAR = Regex("""(?<!\*)\*(?!\*)""")

/** Finds the numbers that open a door or unlock something. A label can stand in front of its number or above it. */
internal fun findPins(markdown: String): List<Finding> {
    val text = markdown.withKeyStars()
    return findPinsIn(rowText(text)).ifEmpty { findPinsIn(columnText(text)) }
}

private fun findPinsIn(text: String): List<Finding> = PIN_WITH_LABEL.findAll(text)
    .filterNot { OTHER_CODE.containsMatchIn(text.substring(0, it.range.first).substringAfterLast('\n')) }
    .map { Finding(FindingKind.PIN, it.groupValues[1].replace(" ", "").replace(KEY_STAR, '*'), link = null) }
    .toList()

/** The rows of tables are fenced, because what stands above a cell is not in the row before it. */
private fun rowText(markdown: String): String = textLines(markdown).joinToString("\n") { if ('\t' in it) "|$it|" else it }

/** Formatting takes stars in pairs, so one on its own is a key to press. */
private fun String.withKeyStars(): String = lines().joinToString("\n") { line ->
    val text = line.replace("\\*", KEY_STAR.toString())
    if (SINGLE_STAR.findAll(text).count() == 1) text.replace(SINGLE_STAR, KEY_STAR.toString()) else text
}
