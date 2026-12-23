package io.hildebrandt.slopscanner.page

import org.junit.Assert.assertEquals
import org.junit.Test

class SheetTest {
    @Test
    fun `an imprecise photo of an A4 page becomes exactly A4`() {
        val sheet = Sheet.of(PageFormat.A4, 1800, 2500)
        assertEquals(595.28, sheet.width, 0.01)
        assertEquals(841.89, sheet.height, 0.01)
        assertEquals(sheet.width, sheet.photoWidth, 0.01)
        assertEquals(sheet.height, sheet.photoHeight, 0.01)
    }

    @Test
    fun `the sheet is turned like the photo`() = assertEquals(841.89, Sheet.of(PageFormat.A4, 2500, 1800).width, 0.01)

    @Test
    fun `a receipt keeps its shape in the middle of the sheet`() {
        val sheet = Sheet.of(PageFormat.A4, 800, 2400)
        assertEquals(sheet.height, sheet.photoHeight, 0.01)
        assertEquals(sheet.height / 3, sheet.photoWidth, 0.01)
        assertEquals((sheet.width - sheet.photoWidth) / 2, sheet.left, 0.01)
    }

    @Test
    fun `without a format the sheet has the shape of the photo`() {
        val sheet = Sheet.of(null, 1000, 2000)
        assertEquals(421.0, sheet.width, 0.01)
        assertEquals(842.0, sheet.photoHeight, 0.01)
    }
}
