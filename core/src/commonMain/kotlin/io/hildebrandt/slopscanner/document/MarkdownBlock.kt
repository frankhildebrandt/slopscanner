package io.hildebrandt.slopscanner.document

import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.CustomNode
import org.commonmark.node.Heading
import org.commonmark.node.Node
import org.commonmark.node.Paragraph

private val CELL_BORDER = Regex("""(?<!\\)\|""")

/** The Markdown of a paragraph or a table cell and its [words] without any markup. */
class BlockPart(val text: String, val words: List<String>)

/**
 * A paragraph, heading, list item or table row that can be corrected on its own. It has several [parts] if
 * it is a table row: its cells.
 */
class MarkdownBlock(private val range: IntRange, val parts: List<BlockPart>, val isRow: Boolean) {
    val words: List<String> get() = parts.flatMap { it.words }

    /** Returns the [markdown] that this block was found in, with new text in its place. */
    fun replaceIn(markdown: String, parts: List<String>): String =
        markdown.replaceRange(range, if (isRow) toRow(parts) else parts.single().trim())

    private fun toRow(cells: List<String>): String =
        cells.joinToString("|", prefix = "|", postfix = "|") { it.replace('\n', ' ').replace(CELL_BORDER, """\\|""").trim() }
}

fun findBlocks(markdown: String): List<MarkdownBlock> = MarkdownDocument.parse(markdown).blockNodes().map { node ->
    val spans = node.getSourceSpans()
    val range = spans.first().inputIndex until spans.last().run { inputIndex + length }
    val text = markdown.substring(range)
    if (node is TableRow) MarkdownBlock(range, node.toParts(text), isRow = true)
    else MarkdownBlock(range, listOf(BlockPart(text, node.plainWords())), isRow = false)
}

/** The nodes of a document that are blocks, in reading order. */
fun Node.blockNodes(): List<Node> {
    val nodes = mutableListOf<Node>()
    accept(object : AbstractVisitor() {
        override fun visit(paragraph: Paragraph) {
            nodes += paragraph
        }

        override fun visit(heading: Heading) {
            nodes += heading
        }

        override fun visit(customNode: CustomNode) {
            if (customNode is TableRow) nodes += customNode else visitChildren(customNode)
        }
    })
    return nodes
}

private fun TableRow.toParts(text: String): List<BlockPart> {
    val words = generateSequence(firstChild) { it.next }.map { it.plainWords() }.toList()
    return text.toCells().mapIndexed { index, cell -> BlockPart(cell, words.getOrElse(index) { emptyList() }) }
}

private fun String.toCells(): List<String> =
    trim().removePrefix("|").replace(Regex("""(?<!\\)\|$"""), "").split(CELL_BORDER).map { it.trim() }
