package io.hildebrandt.slopscanner.finding

/**
 * Digits in groups. There is no more than a space, a slash, a hyphen or a bracket between them. The text recognition
 * likes to miss the space after a label of one letter, as in "T+49". It starts by looking ahead, because looking behind
 * goes through the whole line on iOS and would take seconds for a page if it were done at every letter.
 */
private val NUMBER = Regex("""(?=[+(\d])(?:(?<![\p{L}\d+/-])|(?<=(?<![\p{L}\d])[TMP])(?=\+))(?<!\d[.,:])\+?\(?\d(?:(?: ?[/()–-]{1,2} ?| )?\d)+(?!\d|[.,:]\d|\p{L})""")

/** What a number that nothing is said about has to look like: a country or an area code and then the rest. */
private val WITH_AREA_CODE = Regex("""(?:\+[1-9]|\(?0[1-9]\d{1,4}\)?[ /–-]).*""")
private val DIGITS_WITH_AREA_CODE = 8..15
private val DIGITS_WITH_LABEL = 5..15

private val PHONE_LABEL = Regex(
    """(?:tel(?:efon|efono|éfono|ephone)?|phone|mobil\w*|m[óo]vil|handy|hotline|ruf|call|(?<![\p{L}\d])[tm](?=[.:]))(?:[.-]{0,2} ?(?:nr|nummer|no|number))?(?:\.? ?(?:/|und|and|y|&|\+) ?(?:tele)?fax)?\W{0,4}$""",
    RegexOption.IGNORE_CASE,
)

/** What stands in front of numbers that nobody can call. */
private val OTHER_LABEL = Regex("""(?:fax|(?<![\p{L}\d])f|nr|nummer|no|number|n[úu]mero|konto|kto|blz|id|code|c[óo]digo)\W{0,4}$""", RegexOption.IGNORE_CASE)

/** In +49 (0)40 the zero is only dialed without the country code. */
private val OPTIONAL_ZERO = Regex("""\(0\)""")

/** Finds the phone numbers in a [line]. Fax numbers are left out. */
internal fun findPhones(line: String): List<Finding> = NUMBER.findAll(line)
    .filter { isPhone(it.value, label = line.substring(0, it.range.first)) }
    .map { Finding(FindingKind.PHONE, it.value, "tel:" + it.value.toDialString()) }
    .toList()

private fun isPhone(number: String, label: String): Boolean {
    val digits = number.count { it.isDigit() }
    return when {
        PHONE_LABEL.containsMatchIn(label) -> digits in DIGITS_WITH_LABEL
        OTHER_LABEL.containsMatchIn(label) -> false
        else -> digits in DIGITS_WITH_AREA_CODE && WITH_AREA_CODE.matches(number)
    }
}

private fun String.toDialString(): String =
    (if (startsWith('+')) replace(OPTIONAL_ZERO, "") else this).filter { it.isDigit() || it == '+' }
