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

    @Test
    fun `an amount stays on one line with its currency`() =
        assertTrue("2 Nächte 124,00\u00A0€ inkl. 7\u00A0% für 3 EURO" in MarkdownDocument.toHtmlPage("2 Nächte 124,00 € inkl. 7 % für 3 EURO"))
}
