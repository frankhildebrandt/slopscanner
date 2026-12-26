package io.hildebrandt.slopscanner.contact

import io.hildebrandt.slopscanner.document.LEGAL_FORM
import io.hildebrandt.slopscanner.document.termForm
import io.hildebrandt.slopscanner.storage.withoutAccents

private val SEPARATOR = Regex("""[,;|•·]| [–-] """)

/** What belongs to an address or a number and not to a name. */
private val NOT_A_NAME = Regex("""[\d@]|www|://""")

private const val DEGREE = """(?:(?:Prof|Dr|Dipl|Ing|Mag|med|jur|rer|nat|h\.c)\b[\p{L}.-]*\s?)*"""
private val PERSON = Regex("""$DEGREE\p{Lu}[\p{L}'’.-]*(?: (?:\p{Lu}[\p{L}'’.-]*|von|vom|van|zu|zur|den|der|de|del|la|y|e)){1,4}""")

/** Shorter words are in an address by chance. */
private const val MIN_WORD = 3
private val UMLAUTS = mapOf("ä" to "ae", "ö" to "oe", "ü" to "ue", "ß" to "ss")

internal class CardHolder(val name: String?, val company: String?, val jobTitle: String?)

/**
 * Tells the name, the company and the profession on a business card apart. The company has a legal form or is called
 * like its website. The email address shows who the person is. Without any of that, a person is what looks like a name.
 */
internal fun findCardHolder(lines: List<String>, emails: List<String>, websites: List<String>): CardHolder {
    val parts = lines.flatMap { it.split(SEPARATOR) }.map(::trimmed).filterNot { it.isEmpty() || NOT_A_NAME.containsMatchIn(it) }
    val jobTitle = parts.find { isJobTitle(it) && !LEGAL_FORM.containsMatchIn(it) }
    val domains = emails.map(::domainOf) + websites.map(::domainOf)

    val registered = lines.map(::trimmed).find { LEGAL_FORM.containsMatchIn(it) }
    val company = registered ?: parts.find { part -> part != jobTitle && domains.any { part.isCalledLike(it) } }
    val persons = parts.filter { PERSON.matches(it) && it != jobTitle && it != company && !LEGAL_FORM.containsMatchIn(it) }
    val person = emails.firstNotNullOfOrNull { persons.findOwner(it) } ?: persons.firstOrNull()

    // Someone who works alone often has a website with their own name.
    if (person == null && registered == null) return CardHolder(company?.toTitleCase(), company = null, jobTitle)
    return CardHolder(person?.toTitleCase(), company, jobTitle)
}

private fun trimmed(text: String): String = text.trim { !it.isLetterOrDigit() && it != '.' }

/** Only the part of the address that someone has chosen: "hotel-adler" of "www.hotel-adler.de/zimmer". */
private fun domainOf(address: String): String =
    address.substringAfter("://").substringAfter('@').substringBefore('/').split('.').dropLast(1).lastOrNull().orEmpty().addressForm()

/** Whether the [domain] begins like this name or has all of its words, in any order. */
private fun String.isCalledLike(domain: String): Boolean {
    val words = split(' ').map { it.addressForm() }.filter { it.isNotEmpty() }
    return domain.length >= MIN_WORD && (words.joinToString("").startsWith(domain) || words.sumOf { it.length } >= MIN_WORD && words.all { it in domain })
}

/** The name with the most words in the [email]. Null if it is one like info@, which has none of them. */
private fun List<String>.findOwner(email: String): String? {
    val user = email.substringBefore('@').addressForm()
    fun String.countWords() = split(' ').map { it.addressForm() }.count { it.length >= MIN_WORD && it in user }
    return maxByOrNull { it.countWords() }?.takeIf { it.countWords() > 0 }
}

/** How a name is written in an address: only letters and digits, and none that a keyboard abroad does not have. */
private fun String.addressForm(): String =
    UMLAUTS.entries.fold(lowercase()) { text, (umlaut, letters) -> text.replace(umlaut, letters) }.withoutAccents().filter { it.isLetterOrDigit() }

/** Many cards have the name in capital letters, but nobody wants it like that among their contacts. */
private fun String.toTitleCase(): String =
    if (any { it.isLowerCase() }) this
    else lowercase().replace(Regex("""(?<!\p{L})\p{L}""")) { it.value.uppercase() }

private fun isJobTitle(text: String): Boolean = termForm(text).let { form -> JOB_TERMS.any { it in form } }
