package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelOutputTest {
    @Test
    fun `invented images are removed`() =
        assertEquals("Text", cleanModelOutput("Text\n\n![Diagram](https://example.com/a.png)"))

    @Test
    fun `a fence around the whole answer is removed`() =
        assertEquals("# Titel\n\nText", cleanModelOutput("```markdown\n# Titel\n\nText\n```"))

    @Test
    fun `a fence is also removed while the answer is still streaming`() =
        assertEquals("# Titel", cleanModelOutput("```markdown\n# Titel"))

    @Test
    fun `line breaks in table cells become spaces`() =
        assertEquals("| a b |", cleanModelOutput("| a<br>b |"))
}
