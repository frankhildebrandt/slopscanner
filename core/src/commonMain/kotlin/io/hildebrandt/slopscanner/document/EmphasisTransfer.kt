package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.recognition.Emphasis
import io.hildebrandt.slopscanner.recognition.Word
import io.hildebrandt.slopscanner.recognition.matchWords
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.Heading
import org.commonmark.node.Node
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.node.Emphasis as ItalicNode

private val WORD = Regex("""\S+""")

/** Makes the words bold and italic that are so in the [photo]. Headings are left as they are. */
fun transferEmphasis(markdown: String, photo: List<Word>): String {
    val document = MarkdownDocument.parse(markdown)
    val texts = document.textNodes()
    val words = texts.flatMap { it.literal.words() }
    val emphases = matchWords(words, photo.map { it.text })
        .map { index -> index?.let { photo[it].emphasis } }
        .iterator()
    var changed = false
    for (text in texts) {
        val runs = text.literal.words().map { StyledText(it, emphases.next() ?: Emphasis()) }.mergeRuns()
        if (text.canBeEmphasized() && runs.any { it.emphasis != Emphasis() }) {
            text.replaceWith(runs)
            changed = true
        }
    }
    return if (changed) MarkdownDocument.render(document) else markdown
}

/** The words of a Markdown document without any markup, in reading order. */
fun plainWords(markdown: String): List<String> =
    MarkdownDocument.parse(markdown).plainWords()

fun Node.plainWords(): List<String> = textNodes().flatMap { it.literal.words() }

private data class StyledText(val text: String, val emphasis: Emphasis)

private fun String.words(): List<String> = WORD.findAll(this).map { it.value }.toList()

private fun Node.textNodes(): List<Text> {
    val nodes = mutableListOf<Text>()
    accept(object : AbstractVisitor() {
        override fun visit(text: Text) {
            nodes += text
        }
    })
    return nodes
}

private fun List<StyledText>.mergeRuns(): List<StyledText> = fold(emptyList()) { runs, next ->
    val last = runs.lastOrNull()
    if (last?.emphasis == next.emphasis) {
        runs.dropLast(1) + last.copy(text = "${last.text} ${next.text}")
    } else {
        runs + next
    }
}

/** Headings and table headers are bold anyway, and existing emphasis must not be nested. */
private fun Text.canBeEmphasized(): Boolean = generateSequence(parent) { it.parent }
    .none { it is Heading || it is StrongEmphasis || it is ItalicNode || it is TableHead }

private fun Text.replaceWith(runs: List<StyledText>) {
    val leading = literal.takeWhile { it.isWhitespace() }
    val trailing = literal.takeLastWhile { it.isWhitespace() }
    runs.forEachIndexed { index, run ->
        if (index > 0 || leading.isNotEmpty()) insertBefore(Text(" "))
        insertBefore(run.toNode())
    }
    if (trailing.isNotEmpty()) insertBefore(Text(" "))
    unlink()
}

private fun StyledText.toNode(): Node {
    var node: Node = Text(text)
    if (emphasis.italic) node = ItalicNode().apply { delimiter = "*"; appendChild(node) }
    if (emphasis.bold) node = StrongEmphasis().apply { delimiter = "**"; appendChild(node) }
    return node
}
