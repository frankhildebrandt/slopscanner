package io.hildebrandt.slopscanner.document

private const val MAX_LENGTH = 40
private const val MIN_LETTERS = 3

/** The issuer stands at the top, so further down there are only other names. */
private const val MAX_LINES = 12

/** Everything from here on is the address. */
private val ADDRESS = Regex(
    """\s*([·•,;|(]|\s[-–]\s|\d|\bC/|\b\p{L}+\s+(str\.|straße|strasse|weg|platz|allee)|\S*(str\.|stra[sß]+e|weg|platz|allee|gasse)(\s|$)).*""",
    RegexOption.IGNORE_CASE,
)
internal val LEGAL_FORM = Regex(
    """(\s+(&\s*Co\.?|g?GmbH|mbH|KG|AG|OHG|UG|GbR|SE|e\.\s?K\.|e\.\s?V\.|Ltd\.?|Limited|Inc\.?|LLC|PLC|S\.?L\.?U?\.?|S\.?A\.?))+\s*$""",
    RegexOption.IGNORE_CASE,
)
private val CONTACT = Regex("""@|www|https?:|\b(tel|telefon|phone|fax|teléfono|mail|inh|inhaber)\b""", RegexOption.IGNORE_CASE)
private val RECIPIENT = Regex("""^(herrn?|frau|familie|an|bill to|sold to|mr|mrs|ms|cliente|sr|sra)\b\W*""", RegexOption.IGNORE_CASE)

/** The first line of a table of services. */
private val TABLE_HEADER = Regex(
    """^(datum|date|fecha|pos|position|menge|anzahl|leistung|beschreibung|bezeichnung|artikel|description|item|qty|quantity|cantidad|concepto|descripción)\b""",
    RegexOption.IGNORE_CASE,
)

/** Finds who has issued a receipt: the first name at its top. The recipient comes later. */
fun findIssuer(lines: List<String>): String? {
    val top = lines.take(MAX_LINES)
    return top.filterIndexed { index, line -> !RECIPIENT.containsMatchIn(line) && !isRecipientOnly(top.getOrNull(index - 1)) }
        .filterNot { CONTACT.containsMatchIn(it) || TABLE_HEADER.containsMatchIn(it) || isReceiptWord(it) }
        .firstNotNullOfOrNull { it.toName() }
}

/** After a line that only says "Herrn", the name is in the next one. */
private fun isRecipientOnly(line: String?): Boolean = line != null && RECIPIENT.matches(line)

private fun String.toName(): String? {
    val name = replace(ADDRESS, "").replace(LEGAL_FORM, "").trim { !it.isLetterOrDigit() }
    if (name.count { it.isLetter() } < MIN_LETTERS) return null
    return if (name.length <= MAX_LENGTH) name else name.take(MAX_LENGTH).substringBeforeLast(' ')
}
