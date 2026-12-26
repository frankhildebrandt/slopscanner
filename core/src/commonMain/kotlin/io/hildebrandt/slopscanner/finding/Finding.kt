package io.hildebrandt.slopscanner.finding

/** What a [Finding] is. A [PIN] opens a door, a [CODE] is a QR code. All but that one are read in the text. */
enum class FindingKind { PIN, PHONE, EMAIL, WEBSITE, ADDRESS, IBAN, CODE }

/** Something in a text that is of use on its own. The [link] opens the app that it is meant for. Null if there is none. */
data class Finding(val kind: FindingKind, val text: String, val link: String?) {
    /** The same for two spellings of the same thing. */
    internal val identity: String get() = link?.lowercase() ?: text
}

/** Finds everything that can be typed in, called, written to, opened, visited or paid to, sorted by kind and without repetitions. */
fun findAll(markdown: String): List<Finding> {
    val lines = textLines(markdown)
    val ibans = lines.flatMap(::findIbans)
    val phones = lines.flatMap(::findPhones).filter { phone -> ibans.none { phone.text in it.text } }
    val emails = lines.flatMap(::findEmails)
    val websites = lines.flatMap(::findWebsites)
    return (findPins(markdown) + phones + emails + websites + findAddresses(columnText(markdown)) + ibans).distinctBy { it.identity }
}
