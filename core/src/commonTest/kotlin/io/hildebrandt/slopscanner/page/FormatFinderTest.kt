package io.hildebrandt.slopscanner.page

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.Test

class FormatFinderTest {
    @Test
    fun `text size tells apart formats of the same shape`() {
        assertEquals(PageFormat.A4, findFormat(listOf(PageShape(1.41, 0.0094))))
        assertEquals(PageFormat.A5, findFormat(listOf(PageShape(1.41, 0.0128))))
    }

    @Test
    fun `books are found by their shape`() =
        assertEquals(PageFormat.BOOK_135, findFormat(listOf(PageShape(1.63, 0.0122))))

    @Test
    fun `a slim book in small print is not taken for a legal pad`() {
        assertEquals(PageFormat.BOOK_135, findFormat(listOf(PageShape(1.66, 0.0088))))
        assertEquals(PageFormat.LEGAL, findFormat(listOf(PageShape(1.65, 0.0076))))
    }

    @Test
    fun `two pages of different shape meet in the middle`() =
        assertEquals(PageFormat.BOOK_135, findFormat(listOf(PageShape(1.61, 0.0088), PageShape(1.74, 0.0088))))

    @Test
    fun `an inexact page does not change the format of the document`() {
        val pages = listOf(PageShape(1.41, 0.009), PageShape(1.5, 0.014), PageShape(1.4, 0.0095))
        assertEquals(PageFormat.A4, findFormat(pages))
    }

    @Test
    fun `a photo without text has no format unless it looks like A4`() {
        assertNull(findFormat(listOf(PageShape(1.56, null))))
        assertEquals(PageFormat.A4, findFormat(listOf(PageShape(1.42, null))))
    }

    @Test
    fun `the large writing on a board does not make it a paperback`() {
        assertNull(findFormat(listOf(PageShape(1.57, 0.04))))
        assertEquals(PageFormat.A4, findFormat(listOf(PageShape(1.4, 0.04))))
    }

    @Test
    fun `a receipt has no format`() = assertNull(findFormat(listOf(PageShape(3.2, 0.008))))
}
