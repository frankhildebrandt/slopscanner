package io.hildebrandt.slopscanner.summary

import kotlin.test.Test
import kotlin.test.assertEquals

class TextPartsTest {
    @Test
    fun `a short text stays in one part`() = assertEquals(listOf("one\n\ntwo"), splitText("one\n\ntwo\n", maxTokens = 100))

    @Test
    fun `a long text is split between its lines`() =
        assertEquals(listOf("first line\nsecond line", "third line"), splitText("first line\nsecond line\nthird line", maxTokens = 8))

    @Test
    fun `digits need more room than letters`() =
        assertEquals(listOf("123456", "123456", "abcdef\nabcdef"), splitText("123456\n123456\nabcdef\nabcdef", maxTokens = 8))

    @Test
    fun `a line that is too long is split as well`() = assertEquals(listOf("1234", "56"), splitText("123456", maxTokens = 4))

    @Test
    fun `an empty text has no parts`() = assertEquals(emptyList(), splitText("\n \n", maxTokens = 4))
}
