package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import kotlin.test.assertEquals
import kotlin.test.Test

class ScanDetailsTest {
    @Test
    fun `details survive being saved`() {
        val file = newFolder() / "scan.properties"
        val all = listOf(
            ScanDetails("Hotel „Zur Mühle“ = 50 %", listOf("0002", "0001"), mapOf("0002" to 43), PageStyle(PageFormat.BOOK_125, PageLook.GRAY), setOf(DocumentTag.LETTER, DocumentTag.TAX), followsLines = true),
            ScanDetails(tags = emptySet()),
            ScanDetails(name = null, style = PageStyle(null, PageLook.COLOR)),
        )
        for (details in all) {
            file.writeDetails(details)
            assertEquals(details, file.readDetails())
        }
    }

    @Test
    fun `scans from before there were details stay as they are`() =
        assertEquals(ScanDetails(style = PageStyle(null, PageLook.ORIGINAL)), (newFolder() / "missing").readDetails())

    @Test
    fun `the only tag of an older scan is kept`() {
        val file = newFolder() / "scan.properties"
        for ((saved, tags) in listOf("RECEIPT" to setOf(DocumentTag.RECEIPT), "OTHER" to emptySet())) {
            file.writeText("kind=$saved")
            assertEquals(tags, file.readDetails().tags, saved)
        }
    }

    @Test
    fun `a damaged number does not keep the scan from being read`() {
        val file = newFolder() / "scan.properties"
        for (damaged in listOf("0002", "0002:", "0002:x", ":")) {
            file.writeText("name=Hotel\nnumbers=0001:4,$damaged")
            assertEquals(ScanDetails("Hotel", numbers = mapOf("0001" to 4)), file.readDetails(), damaged)
        }
    }
}
