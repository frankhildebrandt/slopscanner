package io.hildebrandt.slopscanner.contact

import io.hildebrandt.slopscanner.finding.Finding
import io.hildebrandt.slopscanner.finding.FindingKind
import io.hildebrandt.slopscanner.finding.findAll
import io.hildebrandt.slopscanner.finding.textLines

private val MOBILE_LABEL = Regex("""(?:mobil\w*|m[óo]vil|handy|cell|(?<![\p{L}\d])m)\W{0,4}$""", RegexOption.IGNORE_CASE)

/** Mobile numbers of Germany, Spain, Great Britain, Austria and Switzerland. */
private val MOBILE_NUMBER = Regex("""tel:(?:(?:\+49|0)1[567]|\+34[67]|\+447|\+436|\+417)\d+""")

/** Says what comes next on a card. */
private val LABEL = Regex("""(?<!\p{L})(?:tele(?:fon|fono|fax)|tel|teléfono|phone|mobil|móvil|handy|fax|e-?mail|mail|web|internet)(?!\p{L})""", RegexOption.IGNORE_CASE)

/** Finds who a business card belongs to. Null if it does not say how to reach anyone. */
fun findContact(markdown: String): Contact? {
    val lines = textLines(markdown)
    val findings = findAll(markdown).groupBy { it.kind }
    fun texts(kind: FindingKind) = findings[kind].orEmpty().map { it.text }

    val emails = texts(FindingKind.EMAIL)
    val phones = findings[FindingKind.PHONE].orEmpty().map { ContactPhone(it.text, isMobile(it, lines)) }
    if (emails.isEmpty() && phones.isEmpty()) return null

    val websites = texts(FindingKind.WEBSITE)
    val address = texts(FindingKind.ADDRESS).firstOrNull()?.toAddress()
    val rest = lines.without(emails + websites + phones.map { it.number } + listOfNotNull(address?.street))
    val holder = findCardHolder(rest, emails, websites)
    return Contact(holder.name, holder.company, holder.jobTitle, phones, emails, websites, address)
}

/** What is left of the lines, taken apart where something was [found]. Short lines are often read as a single one. */
private fun List<String>.without(found: List<String>): List<String> =
    flatMap { line -> found.fold(line) { rest, text -> rest.replace(text, "\t") }.replace(LABEL, "\t").split('\t') }

private fun isMobile(phone: Finding, lines: List<String>): Boolean =
    MOBILE_NUMBER.matches(phone.link.orEmpty()) ||
        lines.any { MOBILE_LABEL.containsMatchIn(it.substringBefore(phone.text, missingDelimiterValue = "")) }

/** Takes a found address apart, which is always written like "Seestraße 14, 88131 Lindau". */
private fun String.toAddress(): ContactAddress {
    val city = substringAfterLast(", ")
    return ContactAddress(substringBeforeLast(", "), city.substringBefore(' '), city.substringAfter(' '))
}
