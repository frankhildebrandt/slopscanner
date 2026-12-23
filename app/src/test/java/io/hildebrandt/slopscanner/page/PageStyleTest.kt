package io.hildebrandt.slopscanner.page

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PageStyleTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a style survives being saved`() {
        val file = folder.newFile()
        for (style in listOf(PageStyle(PageFormat.BOOK_125, PageLook.GRAY), PageStyle(null, PageLook.COLOR))) {
            file.writeStyle(style)
            assertEquals(style, file.readStyle())
        }
    }

    @Test
    fun `scans from before there were styles stay as they are`() =
        assertEquals(PageStyle(null, PageLook.ORIGINAL), folder.root.resolve("missing").readStyle())
}
