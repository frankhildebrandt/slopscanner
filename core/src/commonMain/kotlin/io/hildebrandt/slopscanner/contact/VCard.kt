package io.hildebrandt.slopscanner.contact

private const val BEGIN = "BEGIN:VCARD"

/** A long value goes on in the next line, which then begins with a space. */
private val FOLD = Regex("""\r?\n[ \t]""")
private val ESCAPED = Regex("""\\(.)""")
private val FIELD_END = Regex("""(?<!\\);""")
private const val ADDRESS_FIELDS = 7

/** A line like "TEL;TYPE=CELL:+49 171 5550142". Some apps put the name of a group in front of it, like "item1.TEL". */
private class Property(line: String) {
    private val head = line.substringBefore(':').uppercase().substringAfter('.')
    val name = head.substringBefore(';')
    val isMobile = "CELL" in head

    private val value = line.substringAfter(':', "")
    val text = value.unescaped()
    val fields = value.split(FIELD_END).map { it.unescaped() }
}

/** Reads the contact that a QR code on a business card holds. Null if it is something else or says nothing about who it is. */
fun readVCard(code: String): Contact? {
    if (!code.trimStart().startsWith(BEGIN, ignoreCase = true)) return null
    val properties = code.replace(FOLD, "").lines().map(::Property).groupBy { it.name }
    fun all(name: String) = properties[name].orEmpty().filter { it.text.isNotEmpty() }
    fun first(name: String) = all(name).firstOrNull()

    val name = first("FN")?.text ?: first("N")?.fields?.toFullName()
    val company = first("ORG")?.fields?.first()?.ifEmpty { null }
    if (name == null && company == null) return null
    return Contact(
        name = name,
        company = company,
        jobTitle = first("TITLE")?.text,
        phones = all("TEL").map { ContactPhone(it.text.removePrefix("tel:"), it.isMobile) },
        emails = all("EMAIL").map { it.text },
        websites = all("URL").map { it.text },
        address = first("ADR")?.fields?.toAddress(),
    )
}

/** The parts are the last name, the first name, more first names and what stands before the name. */
private fun List<String>.toFullName(): String? =
    listOfNotNull(getOrNull(3), getOrNull(1), getOrNull(2), first()).filter { it.isNotEmpty() }.joinToString(" ").ifEmpty { null }

/** The parts are a post office box, an addition, the street, the city, the region, the postal code and the country. */
private fun List<String>.toAddress(): ContactAddress? =
    takeIf { size == ADDRESS_FIELDS }?.let { ContactAddress(street = it[2], postalCode = it[5], city = it[3]) }

private fun String.unescaped(): String =
    replace(ESCAPED) { if (it.groupValues[1].equals("n", ignoreCase = true)) "\n" else it.groupValues[1] }.trim()
