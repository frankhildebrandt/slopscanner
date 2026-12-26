package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.storage.SavedCode
import kotlin.test.Test
import kotlin.test.assertEquals
import okio.Path.Companion.toPath

class DocumentContactsTest {
    private val jonas = "Jonas Weber\nTel. 0221 5550142\njonas.weber@adler.example"
    private val eva = "Eva Muster\nTel. 0221 5550143\neva.muster@lerche.example"
    private val code = "BEGIN:VCARD\nFN:Jonas Weber\nORG:Adler GmbH\nEND:VCARD"

    private fun page(markdown: String, vararg codes: String) = "0001.jpg".toPath().let { path ->
        DocumentPage(path, path, raw = null, markdown, codes = codes.map { SavedCode(it, path) })
    }

    private fun names(state: DocumentState) = state.contacts.map { it.label }

    @Test
    fun `every card in a document is a contact`() =
        assertEquals(listOf("Jonas Weber", "Eva Muster"), names(DocumentState(pages = listOf(page(jonas), page("Wir bauen Maschinen."), page(eva)))))

    @Test
    fun `a code on the back counts more than the front`() =
        assertEquals(listOf("Jonas Weber, Adler GmbH"), names(DocumentState(pages = listOf(page(jonas), page("", code)))))

    @Test
    fun `contacts keep the order of the pages`() =
        assertEquals(listOf("Eva Muster", "Jonas Weber, Adler GmbH"), names(DocumentState(pages = listOf(page(eva), page(jonas, code)))))

    @Test
    fun `only a card or a code makes a contact`() {
        assertEquals(emptyList(), names(DocumentState(pages = listOf(page(jonas)), chosenTags = setOf(DocumentTag.LETTER))))
        assertEquals(1, DocumentState(pages = listOf(page("Komm vorbei!", code))).contacts.size)
    }
}
