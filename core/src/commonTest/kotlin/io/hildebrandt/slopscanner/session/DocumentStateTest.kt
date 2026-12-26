package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.event.EventNotes
import kotlin.test.assertEquals
import kotlin.test.Test
import okio.Path.Companion.toPath

class DocumentStateTest {
    private fun page(markdown: String = "text", recognized: String = "text") =
        "0001.jpg".toPath().let { DocumentPage(it, it, raw = null, markdown, recognized = recognized) }

    private fun state(pageCount: Int) = DocumentState(pages = List(pageCount) { page() })

    @Test
    fun `the page of a search hit is kept until the pages have been loaded`() {
        assertEquals(2, state(pageCount = 0).openPage(2))
        assertEquals(2, state(pageCount = 3).openPage(2))
    }

    @Test
    fun `the last page takes the place of one that is gone`() = assertEquals(1, state(pageCount = 2).openPage(2))

    @Test
    fun `only a text that the user has changed is corrected`() =
        assertEquals(listOf(false, true), listOf(page(), page(markdown = "changed")).map { it.isCorrected })

    @Test
    fun `the calendar gets the check-in details without the PIN from the following lines`() {
        val text = "Check-in 31.12.2030\nZimmer 204\nPIN: 4 7 1 1#\nOrt: Seestraße 14, 88131 Lindau"
        val document = DocumentState(name = "Hotel Adler 4711", pages = listOf(page(text)))
        val event = document.events.single()
        assertEquals("Hotel Adler ••••", event.title)
        assertEquals("Seestraße 14, 88131 Lindau", event.place)
        assertEquals("Check-in 31.12.2030\nZimmer 204\nPIN: ••••#\nOrt: Seestraße 14, 88131 Lindau", event.note)
        assertEquals(listOf("4711#"), document.stay?.pins)
        assertEquals(text, document.markdown)
    }

    @Test
    fun `a PIN under a column heading stays private even when the page also has another code`() {
        val text = "Check-in 31.12.2030\nTürcode: 1234\n|Zimmer|PIN|\n|---|---|\n|1204|4711|"
        val event = DocumentState(pages = listOf(page(text))).events.single()
        assertEquals("Check-in 31.12.2030\nTürcode: ••••\nZimmer, PIN\n1204, ••••", event.note)
    }

    @Test
    fun `the calendar also hides the PIN in model fields and their supporting text`() {
        val text = "Hotel Adler 31.12.2030 Türcode: 580146#"
        val notes = EventNotes.of(text, "2030-12-31 | - | - | - | Check-in 58-01-46 | Hotel Adler 58 01 46")
        val event = DocumentState(pages = listOf(page(text)), eventNotes = notes).events.single()
        assertEquals("Check-in ••••", event.title)
        assertEquals("Hotel Adler ••••", event.place)
        assertEquals("Hotel Adler 31.12.2030 Türcode: ••••#", event.note)
    }
}
