package io.hildebrandt.slopscanner.document

import org.commonmark.node.ListItem
import org.commonmark.node.Node

const val PAGE_LINK_SCHEME = "page"
const val BLOCK_LINK_SCHEME = "block"

/** Characters without a meaning of their own, so they never appear in a text. */
private const val MARK_START = '\uE000'
private const val MARK_END = '\uE001'
private val MARK = Regex("$MARK_START(\\d+)$MARK_END")
private val BLOCK_MARK = Regex("<p>$MARK_START(\\d+)$MARK_END</p>")

/** What the link to a page says, above its text or within a sentence. */
class PageLabel(val heading: String, val number: String)

/** The place of a block: the index of its page and its index on that page. */
data class BlockPlace(val page: Int, val block: Int) {
    override fun toString(): String = "$page:$block"

    companion object {
        fun parse(text: String): BlockPlace = text.split(':').let { (page, block) -> BlockPlace(page.toInt(), block.toInt()) }
    }
}

/**
 * Renders [pages] as one text to read on the screen. A tap on a block follows a link to its place, like
 * block:0:3. Each page begins with a link to its index, like page:0, which is left out when text is copied.
 * Where a sentence runs over the page break, the link is a short one inside of it.
 */
fun renderPages(pages: List<String>, hint: String, label: (Int) -> PageLabel): String {
    val document = MarkdownDocument.parse(joinPages(pages) { "$MARK_START$it$MARK_END" })
    val body = MarkdownDocument.toHtml(document, placesOf(document, firstPage = 0))
    val withHeadings = BLOCK_MARK.replace(body) { link(it, "page") { index -> label(index).heading } }
    return screenPage(hint, MARK.replace(withHeadings) { link(it, "turn") { index -> label(index).number } })
}

/** Renders the page with the given [index] on its own, without a link to it. */
fun renderPage(markdown: String, index: Int, hint: String): String {
    val document = MarkdownDocument.parse(markdown)
    return screenPage(hint, MarkdownDocument.toHtml(document, placesOf(document, firstPage = index)))
}

/** Renders a text that belongs to no page. The [hint] above it is left out when text is copied. */
fun renderText(markdown: String, hint: String): String =
    screenPage(hint, MarkdownDocument.toHtml(MarkdownDocument.parse(markdown), emptyMap()))

private fun link(mark: MatchResult, style: String, text: (Int) -> String): String {
    val index = mark.groupValues[1].toInt()
    return """<a class="$style" href="$PAGE_LINK_SCHEME:$index" data-place="${BlockPlace(index, 0)}">${text(index)}</a>"""
}

/** Counts the blocks of every page. One that runs over the page break is the first block of the next page, too. */
private fun placesOf(document: Node, firstPage: Int): Map<Node, BlockPlace> = buildMap {
    var next = BlockPlace(firstPage, 0)
    for (node in document.blockNodes()) {
        val text = node.plainWords().joinToString(" ")
        val isMark = MARK.matches(text)
        if (!isMark) {
            put(node, next)
            (node.parent as? ListItem)?.takeIf { it.firstChild == node }?.let { put(it, next) }
            next = next.copy(block = next.block + 1)
        }
        MARK.findAll(text).lastOrNull()?.let { next = BlockPlace(it.groupValues[1].toInt(), if (isMark) 0 else 1) }
    }
}

private fun screenPage(hint: String, body: String): String =
    MarkdownDocument.htmlPage("""<p class="hint">$hint</p>$body<script>$FOLLOW_TAPS</script>""", SCREEN_STYLE)

/**
 * Follows the light or dark theme and lets the background of the app shine through. On iOS, only what has a pointer
 * can be tapped.
 */
private const val SCREEN_STYLE = """
    :root { color-scheme: light dark }
    body { color: CanvasText; background: transparent; font-family: system-ui, sans-serif }
    [data-place] { cursor: pointer }
    blockquote { color: inherit; opacity: .7 }
    .hint { margin: 0 0 16px; font-size: 14px; opacity: .7; user-select: none }
    .page { display: block; margin: 24px 0 8px; padding: 12px 0 4px; border-top: 1px solid; color: inherit;
        font-size: 14px; opacity: .7; text-align: right; text-decoration: none; user-select: none }
    .hint + .page { margin-top: 0; padding-top: 0; border-top: none }
    .turn { margin: 0 2px; padding: 1px 5px; border-radius: 6px; background: rgb(128 128 128 / .25); color: inherit;
        font-size: 12px; text-decoration: none; vertical-align: 1px; user-select: none }
"""

/** A tap behind the mark of a page break belongs to the next page. Selecting text is not a tap. */
private const val FOLLOW_TAPS = """
    document.addEventListener('click', event => {
        const block = event.target.closest('[data-place]');
        if (!block || event.target.closest('a') || !getSelection().isCollapsed) return;
        const isBefore = turn => {
            const box = turn.getBoundingClientRect();
            return box.bottom < event.clientY || box.top <= event.clientY && box.right < event.clientX;
        };
        const place = [block, ...[...block.querySelectorAll('.turn')].filter(isBefore)].pop().dataset.place;
        location.href = '$BLOCK_LINK_SCHEME:' + place;
    });
"""
