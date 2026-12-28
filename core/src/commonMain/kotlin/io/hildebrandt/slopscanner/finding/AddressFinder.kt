package io.hildebrandt.slopscanner.finding

private const val HOUSE_NUMBER = """\d{1,4}(?: ?[a-zA-Z](?![\p{L}\d]))?(?: ?[-/+] ?\d{1,4}(?: ?[a-zA-Z](?![\p{L}\d]))?)?"""
private const val CITY =
    """(?:(?:Bad|Sankt|St\.|San|Santa|Las|Los|La|El|Den|Neu|Alt) )?\p{Lu}[\p{L}’'-]+(?:(?: (?:am|an der|im|bei|de|del|de la) |/)\p{Lu}[\p{L}-]+)?"""

/** The end of a line with a house number, and then a postal code and a city, which are usually in the next line. */
private val ADDRESS = Regex("""([^\n]*?\p{L}\.? ?$HOUSE_NUMBER)(?:\s*[,•·;–-]\s*|\s+)(?:(?:D|A|CH|E)-)?(\d{4,5} $CITY)""")

/** Rules out most texts, because looking for a whole address takes long. */
private val POSTAL_CODE = Regex("""\d{4,5} \p{Lu}""")

private const val STREET_WORD = """(?:str(?:aße|asse|\.)|weg|platz|allee|gasse|ring|damm|ufer|chaussee|markt|stieg)"""
private const val STREET_PREFIX = """(?:(?:alte|neue|gro(?:ß|ss)e|kleine|obere|untere|lange|hohe|am|an der) )?"""

/** A name that can only be one of a street, wherever it is in a line. */
private val CERTAIN_STREET = Regex(
    """(?<![\p{L}-])(?:$STREET_PREFIX[\p{L}-]*(?:(?<=\p{L}) )?$STREET_WORD|(?:C/|calle|avda\.?|avenida|plaza|paseo)(?: \p{L}+){1,4}) ?$HOUSE_NUMBER$""",
    RegexOption.IGNORE_CASE,
)

/** Up to four words that have a line for themselves. */
private val WHOLE_LINE = Regex("""(?:[\p{L}/.’'-]+ ?){1,4}$HOUSE_NUMBER""")
private val NO_STREET = Regex("""^(?:rechnung|seite|nr|tel|fax|kunde|datum|invoice|page|phone|factura|página)""", RegexOption.IGNORE_CASE)

/** Finds complete addresses in a [text] whose lines are in the right order. */
internal fun findAddresses(text: String): List<Finding> =
    if (POSTAL_CODE.containsMatchIn(text)) ADDRESS.findAll(text).mapNotNull(::addressFrom).toList() else emptyList()

private fun addressFrom(match: MatchResult): Finding? {
    val (line, city) = match.destructured
    val street = streetIn(line.trim())?.takeUnless { it.containsLabelledPin() } ?: return null
    val address = "$street, $city"
    return Finding(FindingKind.ADDRESS, address, MAP_SEARCH + address.percentEncoded())
}

private fun streetIn(line: String): String? =
    if (WHOLE_LINE.matches(line) && !NO_STREET.containsMatchIn(line)) line else CERTAIN_STREET.find(line)?.value

/** What shows a place on a map when an address is added to it. */
internal expect val MAP_SEARCH: String

private fun String.percentEncoded(): String = encodeToByteArray().joinToString("") { byte ->
    val char = byte.toInt().toChar()
    if (char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9') char.toString()
    else "%" + byte.toUByte().toString(16).uppercase().padStart(2, '0')
}
