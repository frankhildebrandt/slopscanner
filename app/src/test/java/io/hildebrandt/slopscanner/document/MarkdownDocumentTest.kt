package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownDocumentTest {
    @Test
    fun `line breaks are kept`() =
        assertTrue("Hauptstraße 12<br>50667 Köln" in MarkdownDocument.toHtmlPage("Hauptstraße 12\n50667 Köln"))

    @Test
    fun `raw HTML is shown as text`() =
        assertFalse("<script>" in MarkdownDocument.toHtmlPage("<script>alert(1)</script>"))
}
