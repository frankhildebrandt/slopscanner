package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.page.PageFormat
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocxWriterTest {
    @Test
    fun `every part is well-formed XML`() {
        val markdown = "# A & B\n\n> Zitat\n\n- x\n  - **y**\n\n3. z\n\n---\n\n`<c>`\n\n| a | b |\n|---|--:|\n| 1 | \u0001 |"
        val parts = unzip(DocxWriter.write(markdown, PageFormat.A4))
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        parts.values.forEach { builder.parse(it.byteInputStream()) }
        assertEquals(6, parts.size)
    }

    @Test
    fun `headings and emphasis use Word formatting`() {
        val xml = documentXmlOf("## Titel\n\nein **fettes** Wort")
        assertTrue("""<w:pStyle w:val="Heading2"/>""" in xml)
        assertTrue("""<w:rPr><w:b/></w:rPr><w:t xml:space="preserve">fettes</w:t>""" in xml)
    }

    @Test
    fun `separate ordered lists count on their own`() {
        val xml = documentXmlOf("1. a\n2. b\n\nText\n\n1. c")
        assertEquals(2, Regex("""<w:numId w:val="1"/>""").findAll(xml).count())
        assertEquals(1, Regex("""<w:numId w:val="2"/>""").findAll(xml).count())
    }

    @Test
    fun `the paper has the size of the format`() {
        val parts = unzip(DocxWriter.write("Text", PageFormat.A5))
        assertTrue("""<w:pgSz w:w="8391" w:h="11906"/>""" in parts.getValue("word/document.xml"))
    }

    private fun documentXmlOf(markdown: String) = unzip(DocxWriter.write(markdown, PageFormat.A4)).getValue("word/document.xml")

    private fun unzip(bytes: ByteArray): Map<String, String> = ZipInputStream(bytes.inputStream()).use { zip ->
        generateSequence { zip.nextEntry }.associate { it.name to zip.readBytes().decodeToString() }
    }
}
