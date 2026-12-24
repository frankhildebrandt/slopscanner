package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ScanDetailsTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `details survive being saved`() {
        val file = folder.newFile()
        val all = listOf(
            ScanDetails("Hotel „Zur Mühle“ = 50 %", listOf("0002", "0001"), mapOf("0002" to 43), PageStyle(PageFormat.BOOK_125, PageLook.GRAY), DocumentKind.LETTER),
            ScanDetails(name = null, style = PageStyle(null, PageLook.COLOR)),
        )
        for (details in all) {
            file.writeDetails(details)
            assertEquals(details, file.readDetails())
        }
    }

    @Test
    fun `scans from before there were details stay as they are`() =
        assertEquals(ScanDetails(style = PageStyle(null, PageLook.ORIGINAL)), folder.root.resolve("missing").readDetails())
}
