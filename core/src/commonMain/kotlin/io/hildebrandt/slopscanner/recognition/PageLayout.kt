package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.document.endsInSplitWord
import io.hildebrandt.slopscanner.document.joinLines
import kotlin.math.abs
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableBody
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.node.BulletList
import org.commonmark.node.Document
import org.commonmark.node.Heading
import org.commonmark.node.ListBlock
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.Text

/** The size of headings relative to the body text. */
private const val TITLE_RATIO = 1.6
private const val HEADING_RATIO = 1.25

/** A line with more digits than this for every letter is something like the number of an account, not a heading. */
private const val MAX_DIGITS_PER_LETTER = 2

/** How far the left edges of lines in one column may differ, relative to the body text height. */
private const val COLUMN_TOLERANCE = 4
private const val INDENT_TOLERANCE = 0.4

/** Derives headings, lists, tables and paragraphs from the position and size of [blocks] of text. */
class PageLayout(private val blocks: List<List<TextLine>>) {
    private val lines = blocks.flatten()
    private val bodyHeight = lines.median { it.height.toDouble() }
    private val bodyLetterHeight = lines.median { it.letterHeight }
    private val standaloneLines = blocks.mapNotNull { it.singleOrNull() }.toSet()
    private val bulletIndents = lines.filter { it.hasBullet }.map { it.words[1].box.left }
    private val headingLevels = findHeadings()
    private val document = Document()

    fun toDocument(): Document {
        val tables = findTables(lines)
        val finished = mutableSetOf<DetectedTable>()
        for (block in blocks) {
            var previous: TextLine? = null
            for (line in block) {
                val table = tables.find { line in it.lines }
                when {
                    table == null -> append(line, previous)
                    finished.add(table) -> document.appendChild(table.toNode())
                }
                previous = line.takeIf { table == null }
            }
        }
        return document
    }

    /** Adds a line to the document. [previous] is the line above it in the same block. */
    private fun append(line: TextLine, previous: TextLine?) {
        val level = headingLevels[line]
        val number = line.listNumber
        when {
            level != null -> appendHeading(line.text, level, continues = headingLevels[previous] == level)
            line.hasBullet -> openList<BulletList>(::bulletList).appendItem(line.textAfterMarker)
            number != null -> openList<OrderedList> { orderedList(number) }.appendItem(line.textAfterMarker)
            line.lostItsBullet(previous) -> openList<BulletList>(::bulletList).appendItem(line.text)
            previous == null || previous in headingLevels -> document.appendChild(paragraph(line.text))
            else -> document.lastParagraph().appendLine(line.text, keepBreak = isDeliberateBreak(previous, line))
        }
    }

    private fun findHeadings(): Map<TextLine, Int> = buildMap {
        for (block in blocks) {
            var previous: TextLine? = null
            for ((line, next) in block.zip(block.drop(1) + null)) {
                val level = line.levelBySize()?.takeUnless { line.isContinuedBy(next) }
                if (level != null && (previous in this || !line.continuesText(previous))) put(line, level)
                previous = line
            }
        }
    }

    /** Lines within a paragraph can seem larger than others, depending on their letters. */
    private fun TextLine.continuesText(previous: TextLine?): Boolean =
        text.first().isLowerCase() || previous != null && !isDeliberateBreak(previous, this)

    /** A word that goes on in ordinary text cannot have begun in a heading. */
    private fun TextLine.isContinuedBy(next: TextLine?): Boolean =
        next != null && endsInSplitWord(text) && next.levelBySize() == null

    private fun TextLine.levelBySize(): Int? = when {
        text.isMostlyNumber() -> null
        sizeRatio() >= TITLE_RATIO -> 1
        sizeRatio() >= HEADING_RATIO -> 2
        isBold && this in standaloneLines -> 2
        else -> null
    }

    /** Larger than the body text by both measures, because neither of them is exact. */
    private fun TextLine.sizeRatio(): Double = minOf(height / bodyHeight, letterHeight / bodyLetterHeight)

    /** The recognizer often misses bullets. Such an item is as far indented as the text of its siblings. */
    private fun TextLine.lostItsBullet(previous: TextLine?): Boolean =
        bulletIndents.any { abs(it - left) < bodyHeight * INDENT_TOLERANCE } &&
            (previous == null || isDeliberateBreak(previous, this))

    /** A line break is deliberate, as in an address, if the next word would still have fitted. */
    private fun isDeliberateBreak(previous: TextLine, next: TextLine): Boolean {
        val columnEnd = lines
            .filter { abs(it.left - previous.left) <= bodyHeight * COLUMN_TOLERANCE }
            .maxOf { it.right }
        return previous.right + bodyHeight + next.words.first().box.width < columnEnd
    }

    private fun appendHeading(text: String, level: Int, continues: Boolean) {
        val open = document.lastChild
        if (continues && open is Heading) {
            open.appendLine(text, keepBreak = false)
        } else {
            document.appendChild(Heading().apply { this.level = level; appendChild(Text(text)) })
        }
    }

    /** Continues the list at the end of the document or starts a new one. */
    private inline fun <reified T : ListBlock> openList(create: () -> T): T =
        document.lastChild as? T ?: create().also {
            it.isTight = true
            document.appendChild(it)
        }
}

private fun bulletList() = BulletList().apply { marker = "-" }

private fun orderedList(start: Int) = OrderedList().apply {
    markerStartNumber = start
    markerDelimiter = "."
}

private fun paragraph(text: String) = Paragraph().apply { appendChild(Text(text)) }

private fun ListBlock.appendItem(text: String) =
    appendChild(ListItem().apply { appendChild(paragraph(text)) })

/** The paragraph that is still open, which is either at the end of the page or in the last list item. */
private fun Document.lastParagraph(): Node =
    generateSequence(lastChild) { it.lastChild }.first { it is Paragraph }

/** Appends a line of text and rejoins a word that was split at the end of the line before. */
private fun Node.appendLine(line: String, keepBreak: Boolean) {
    if (keepBreak) {
        appendChild(SoftLineBreak())
        appendChild(Text(line))
        return
    }
    val open = lastChild as Text
    open.literal = joinLines(open.literal, line)
}

private fun DetectedTable.toNode() = TableBlock().apply {
    appendChild(TableHead().apply { appendChild(tableRow(rows.first(), isHeader = true)) })
    appendChild(TableBody().apply { rows.drop(1).forEach { appendChild(tableRow(it, isHeader = false)) } })
}

private fun tableRow(cells: List<String>, isHeader: Boolean) = TableRow().apply {
    for (cell in cells) {
        appendChild(TableCell().apply { this.isHeader = isHeader; appendChild(Text(cell)) })
    }
}

private fun String.isMostlyNumber(): Boolean {
    val letters = count { it.isLetter() }
    return letters == 0 || count { it.isDigit() } > letters * MAX_DIGITS_PER_LETTER
}

/** The median weighted by text length, so that many short labels do not outweigh the body text. */
private fun List<TextLine>.median(measure: (TextLine) -> Double): Double {
    val values = flatMap { line -> List(line.text.length) { measure(line) } }.sorted()
    return values.getOrElse(values.size / 2) { 1.0 }
}
