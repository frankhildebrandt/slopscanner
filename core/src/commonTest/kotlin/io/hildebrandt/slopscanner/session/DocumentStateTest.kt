package io.hildebrandt.slopscanner.session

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
}
