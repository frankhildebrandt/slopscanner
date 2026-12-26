package io.hildebrandt.slopscanner.contact

/** The [number] is written as on the card. If it is not [isMobile], it belongs to the workplace. */
data class ContactPhone(val number: String, val isMobile: Boolean)

data class ContactAddress(val street: String, val postalCode: String, val city: String)

/** Someone to be reached. Either the [name] or the [company] can be missing, and so can everything else. */
data class Contact(
    val name: String? = null,
    val company: String? = null,
    val jobTitle: String? = null,
    val phones: List<ContactPhone> = emptyList(),
    val emails: List<String> = emptyList(),
    val websites: List<String> = emptyList(),
    val address: ContactAddress? = null,
) {
    /** Who it is, as short as possible. */
    val label: String get() = listOfNotNull(name, company).ifEmpty { phones.map { it.number } + emails }.joinToString()
}
