package io.hildebrandt.slopscanner.storage

import kotlin.test.Test
import kotlin.test.assertEquals

class PageRemakerTest {
    private val directory = newFolder()

    @Test
    fun `both halves of an open book are made from the same photo`() {
        val pages = listOf(page(1, "left", "spread"), page(2, "right", "spread"), page(3, "next left", "next spread"))
        assertEquals(listOf(listOf(1, 2), listOf(3)), pages.groups())
    }

    @Test
    fun `a photo that was added twice is not an open book`() {
        val pages = listOf(page(1, "page", "photo"), page(2, "page", "photo"))
        assertEquals(listOf(listOf(1), listOf(2)), pages.groups())
    }

    @Test
    fun `pages without a photo stay as they are`() {
        val pages = listOf(page(1, "old", raw = null), page(2, "new", "photo"))
        assertEquals(listOf(listOf(2)), pages.groups())
    }

    private fun List<ScanPage>.groups() = groupByPhoto().map { group -> group.map { it.original.pageName.toInt() } }

    private fun page(number: Int, content: String, raw: String?): ScanPage {
        val original = directory / photoName(number)
        original.writeText(content)
        raw?.let { original.rawPhoto().writeText(it) }
        return ScanPage(original, original, raw?.let { original.rawPhoto() }, markdown = null, number = null)
    }
}
