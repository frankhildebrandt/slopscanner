package io.hildebrandt.slopscanner.storage

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.Test
import okio.IOException

class TextFileTest {
    private val folder = newFolder()
    private val file = folder / "0001.md"

    @Test
    fun `a new text leaves nothing of the old one behind`() {
        for (text in listOf("a long text", "short")) file.replaceText(text)
        assertEquals("short", file.readText())
        assertEquals(listOf(file), files.list(folder))
    }

    @Test
    fun `the old text stays if the new one cannot be written`() {
        file.replaceText("old")
        files.createDirectory(file.newVersion)
        assertFailsWith<IOException> { file.replaceText("new") }
        assertEquals("old", file.readText())
    }
}
