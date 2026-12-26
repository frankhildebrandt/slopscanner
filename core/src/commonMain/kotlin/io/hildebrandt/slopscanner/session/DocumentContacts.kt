package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.contact.Contact
import io.hildebrandt.slopscanner.contact.findContact
import io.hildebrandt.slopscanner.contact.readVCard
import io.hildebrandt.slopscanner.document.DocumentTag

/**
 * Everyone whose business card is on one of the [pages], in their order. A QR code with a contact cannot be misread, so
 * it counts more than the text, whether it is next to it or on the back of the card. It does not even need a card.
 */
internal fun contactsOf(pages: List<DocumentPage>, tags: Set<DocumentTag>): List<Contact> {
    val fromCodes = pages.associateWith { page -> page.codes.mapNotNull { readVCard(it.content) } }
    val isCard = DocumentTag.BUSINESS_CARD in tags
    val all = pages.flatMap { page ->
        fromCodes.getValue(page).ifEmpty { if (isCard) listOfNotNull(findContact(page.markdown)) else emptyList() }
    }
    val certain = fromCodes.values.flatten().toSet()
    return all.groupBy { it.name?.lowercase() ?: it }.values.map { same -> same.find { it in certain } ?: same.first() }
}
