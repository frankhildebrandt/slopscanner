package io.hildebrandt.slopscanner.finding

private val CANDIDATE = Regex("""(?<![\p{L}\d])[A-Z]{2}\d{2}(?: ?[A-Z\d])+""")
private val LENGTHS = mapOf(
    "AT" to 20, "BE" to 16, "CH" to 21, "CZ" to 24, "DE" to 22, "DK" to 18, "ES" to 24, "FI" to 18, "FR" to 27, "GB" to 22,
    "IE" to 22, "IT" to 27, "LI" to 21, "LU" to 20, "NL" to 18, "NO" to 15, "PL" to 28, "PT" to 25, "SE" to 24,
)
private const val COUNTRY_AND_CHECK = 4
private const val GROUP = 4
private const val MODULUS = 97
private const val FIRST_LETTER_VALUE = 10

/** Finds the bank accounts in a [line]. The check digits tell if one has been misread or is partly hidden. */
internal fun findIbans(line: String): List<Finding> = CANDIDATE.findAll(line).mapNotNull { match ->
    val text = match.value.replace(" ", "")
    val iban = LENGTHS[text.take(2)]?.takeIf { it <= text.length }?.let(text::take)
    iban?.takeIf(::isValid)?.let { Finding(FindingKind.IBAN, it.chunked(GROUP).joinToString(" "), link = null) }
}.toList()

private fun isValid(iban: String): Boolean =
    (iban.drop(COUNTRY_AND_CHECK) + iban.take(COUNTRY_AND_CHECK)).fold(0) { rest, char ->
        if (char.isDigit()) (rest * 10 + char.digitToInt()) % MODULUS else (rest * 100 + (char - 'A') + FIRST_LETTER_VALUE) % MODULUS
    } == 1
