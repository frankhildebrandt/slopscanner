package io.hildebrandt.slopscanner.document

import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.CustomBlock
import org.commonmark.node.CustomNode
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.node.ThematicBreak

/** Translates a Markdown syntax tree into WordprocessingML paragraphs and tables. */
internal class DocxBody : AbstractVisitor() {
    private val body = StringBuilder()
    private val numberings = mutableListOf<ListNumbering>()
    private val openLists = ArrayDeque<ListNumbering>()
    private var itemNeedsMarker = false
    private var bold = false
    private var italic = false
    private var quoted = false

    val xml: String get() = body.toString()
    val lists: List<ListNumbering> get() = numberings

    override fun visit(heading: Heading) =
        paragraph("""<w:pStyle w:val="Heading${heading.level}"/>""") { visitChildren(heading) }

    override fun visit(paragraph: Paragraph) =
        paragraph(paragraphProperties()) { visitChildren(paragraph) }

    override fun visit(blockQuote: BlockQuote) {
        quoted = true
        visitChildren(blockQuote)
        quoted = false
    }

    override fun visit(bulletList: BulletList) = list(bulletList, start = null)

    override fun visit(orderedList: OrderedList) = list(orderedList, start = orderedList.markerStartNumber ?: 1)

    override fun visit(listItem: ListItem) {
        itemNeedsMarker = true
        visitChildren(listItem)
        if (itemNeedsMarker) paragraph(paragraphProperties()) {}
    }

    override fun visit(fencedCodeBlock: FencedCodeBlock) = codeParagraph(fencedCodeBlock.literal.orEmpty())

    override fun visit(indentedCodeBlock: IndentedCodeBlock) = codeParagraph(indentedCodeBlock.literal.orEmpty())

    override fun visit(htmlBlock: HtmlBlock) = paragraph(paragraphProperties()) { run(htmlBlock.literal.orEmpty()) }

    override fun visit(thematicBreak: ThematicBreak) =
        paragraph("""<w:pBdr><w:bottom w:val="single" w:sz="6" w:space="1" w:color="999999"/></w:pBdr>""") {}

    override fun visit(emphasis: Emphasis) {
        val outer = italic
        italic = true
        visitChildren(emphasis)
        italic = outer
    }

    override fun visit(strongEmphasis: StrongEmphasis) {
        val outer = bold
        bold = true
        visitChildren(strongEmphasis)
        bold = outer
    }

    override fun visit(text: Text) = run(text.literal)

    override fun visit(code: Code) = run(code.literal, monospace = true)

    override fun visit(htmlInline: HtmlInline) = run(htmlInline.literal.orEmpty())

    override fun visit(softLineBreak: SoftLineBreak) = lineBreak()

    override fun visit(hardLineBreak: HardLineBreak) = lineBreak()

    override fun visit(customBlock: CustomBlock) =
        if (customBlock is TableBlock) table(customBlock) else visitChildren(customBlock)

    override fun visit(customNode: CustomNode) = when (customNode) {
        is TableRow -> element("w:tr") { visitChildren(customNode) }
        is TableCell -> tableCell(customNode)
        else -> visitChildren(customNode)
    }

    private fun list(list: Node, start: Int?) {
        val numbering = ListNumbering(id = numberings.size + 1, start = start)
        numberings += numbering
        openLists.addLast(numbering)
        visitChildren(list)
        openLists.removeLast()
    }

    /** Word requires every table to be followed by a paragraph, hence the empty one at the end. */
    private fun table(table: TableBlock) {
        element("w:tbl") {
            body.append(tablePropertiesXml)
            element("w:tblGrid") { repeat(table.columnCount()) { body.append("<w:gridCol/>") } }
            visitChildren(table)
        }
        paragraph("") {}
    }

    private fun tableCell(cell: TableCell) = element("w:tc") {
        val alignment = when (cell.alignment) {
            TableCell.Alignment.CENTER -> "center"
            TableCell.Alignment.RIGHT -> "right"
            else -> "left"
        }
        bold = cell.isHeader
        paragraph("""<w:spacing w:after="0"/><w:jc w:val="$alignment"/>""") { visitChildren(cell) }
        bold = false
    }

    /** Only the first paragraph of a list item carries the marker, the others are just indented. */
    private fun paragraphProperties(): String {
        val list = openLists.lastOrNull()
        val level = (openLists.size - 1).coerceAtMost(MAX_LIST_LEVEL)
        return when {
            list == null -> if (quoted) """<w:pStyle w:val="Quote"/>""" else ""
            itemNeedsMarker -> {
                itemNeedsMarker = false
                """<w:numPr><w:ilvl w:val="$level"/><w:numId w:val="${list.id}"/></w:numPr>"""
            }
            else -> """<w:ind w:left="${(level + 1) * LIST_INDENT}"/>"""
        }
    }

    private fun codeParagraph(code: String) = paragraph("""<w:pStyle w:val="Code"/>""") {
        code.trimEnd().lines().forEachIndexed { index, line ->
            if (index > 0) lineBreak()
            run(line)
        }
    }

    private fun paragraph(properties: String, content: () -> Unit) = element("w:p") {
        if (properties.isNotEmpty()) body.append("<w:pPr>$properties</w:pPr>")
        content()
    }

    private fun run(text: String, monospace: Boolean = false) = element("w:r") {
        val properties = buildString {
            if (monospace) append("""<w:rFonts w:ascii="Courier New" w:hAnsi="Courier New" w:cs="Courier New"/>""")
            if (bold) append("<w:b/>")
            if (italic) append("<w:i/>")
        }
        if (properties.isNotEmpty()) body.append("<w:rPr>$properties</w:rPr>")
        body.append("""<w:t xml:space="preserve">${text.escapeXml()}</w:t>""")
    }

    private fun lineBreak() {
        body.append("<w:r><w:br/></w:r>")
    }

    private fun element(name: String, content: () -> Unit) {
        body.append("<$name>")
        content()
        body.append("</$name>")
    }
}

/** One list instance in the document. [start] is null for bullet lists. */
internal data class ListNumbering(val id: Int, val start: Int?)

internal const val MAX_LIST_LEVEL = 8
internal const val LIST_INDENT = 720

private fun TableBlock.columnCount(): Int =
    generateSequence(firstChild?.firstChild?.firstChild) { it.next }.count()

/** Escapes markup and drops control characters, which XML 1.0 forbids even when escaped. */
internal fun String.escapeXml(): String =
    filter { it >= ' ' || it == '\t' || it == '\n' }
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
