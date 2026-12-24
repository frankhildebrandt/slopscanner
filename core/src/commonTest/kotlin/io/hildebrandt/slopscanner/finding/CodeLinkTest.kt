package io.hildebrandt.slopscanner.finding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CodeLinkTest {
    @Test
    fun `a code opens what it links to`() {
        assertEquals("https://adler.example/?id=7", codeLink("https://adler.example/?id=7"))
        assertEquals("HTTPS://ADLER.EXAMPLE", codeLink("HTTPS://ADLER.EXAMPLE\n"))
        assertEquals("mailto:info@adler.example", codeLink("mailto:info@adler.example"))
    }

    @Test
    fun `other codes are only read`() {
        assertNull(codeLink("V0;4711;Kassenbeleg-V1;Beleg^20.00_5.00_0.00_0.00_0.00^25.00:Unbar"))
        assertNull(codeLink("Mehr auf https://adler.example"))
        assertNull(codeLink("javascript:alert(1)"))
    }
}
