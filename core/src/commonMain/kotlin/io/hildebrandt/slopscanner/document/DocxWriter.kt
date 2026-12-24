package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.page.PageFormat

/** Packs a Markdown document into a Word file. */
object DocxWriter {
    fun write(markdown: String, format: PageFormat): ByteArray {
        val body = DocxBody().also { MarkdownDocument.parse(markdown).accept(it) }
        return ZipWriter().apply {
            add("[Content_Types].xml", contentTypesXml)
            add("_rels/.rels", packageRelationshipsXml)
            add("word/_rels/document.xml.rels", documentRelationshipsXml)
            add("word/document.xml", documentXml(body.xml, format))
            add("word/styles.xml", stylesXml)
            add("word/numbering.xml", numberingXml(body.lists))
        }.finish()
    }
}
