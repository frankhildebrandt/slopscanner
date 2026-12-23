package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.page.PageFormat
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Packs a Markdown document into a Word file. */
object DocxWriter {
    fun write(markdown: String, format: PageFormat): ByteArray {
        val body = DocxBody().also { MarkdownDocument.parse(markdown).accept(it) }
        return zip(
            "[Content_Types].xml" to contentTypesXml,
            "_rels/.rels" to packageRelationshipsXml,
            "word/_rels/document.xml.rels" to documentRelationshipsXml,
            "word/document.xml" to documentXml(body.xml, format),
            "word/styles.xml" to stylesXml,
            "word/numbering.xml" to numberingXml(body.lists),
        )
    }

    private fun zip(vararg parts: Pair<String, String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            for ((path, content) in parts) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }
}
