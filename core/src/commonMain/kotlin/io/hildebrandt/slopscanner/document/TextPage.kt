package io.hildebrandt.slopscanner.document

import org.commonmark.node.ListItem
import org.commonmark.node.Node

const val PAGE_LINK_SCHEME = "page"
const val EDIT_LINK_SCHEME = "edit"
const val BLOCK_LINK_SCHEME = "block"

/** Characters without a meaning of their own, so they never appear in a text. */
private const val MARK_START = '\uE000'
private const val MARK_END = '\uE001'
private val MARK = Regex("$MARK_START(\\d+)$MARK_END")
private const val DOUBT_START = "\uE002"
private const val DOUBT_END = "\uE003"
private val MARK_OR_WORD = Regex("$MARK_START(\\d+)$MARK_END|[^\\s$MARK_START$MARK_END]+")
private val BLOCK_MARK = Regex("<p>$MARK_START(\\d+)$MARK_END</p>")

/** What stands above the text of a page: its [title] and the links to its [original] and to [edit] it. Within a sentence, its [number] is the link. */
class PageLabel(val title: String, val original: String, val edit: String, val number: String)

/** The place of a block: the index of its page and its index on that page. */
data class BlockPlace(val page: Int, val block: Int) : Comparable<BlockPlace> {
    override fun toString(): String = "$page:$block"

    override fun compareTo(other: BlockPlace): Int = compareValuesBy(this, other, { it.page }, { it.block })

    companion object {
        fun parse(text: String): BlockPlace = text.split(':').let { (page, block) -> BlockPlace(page.toInt(), block.toInt()) }
    }
}

/**
 * Renders [pages] as one text to read on the screen. A tap on a block follows a link to its place, like
 * block:0:3. Each page begins with links to look at it, like page:0, and to edit it, like edit:0, which are left out
 * when text is copied. Where a sentence runs over the page break, there is only a short link to the page inside of it.
 * Every word that [isDoubtful] stands out. The words of a page are counted from 0.
 */
fun renderPages(
    pages: List<String>,
    hint: String,
    isDoubtful: (page: Int, word: Int) -> Boolean = { _, _ -> false },
    label: (Int) -> PageLabel,
): String {
    val document = MarkdownDocument.parse(joinPages(pages) { "$MARK_START$it$MARK_END" })
    document.markDoubts(isDoubtful)
    val body = MarkdownDocument.toHtml(document, placesOf(document)).replace(DOUBT_START, "<mark>").replace(DOUBT_END, "</mark>")
    val withHeadings = BLOCK_MARK.replace(body) { it.pageIndex.let { index -> heading(index, label(index)) } }
    return screenPage(hint, MARK.replace(withHeadings) { it.pageIndex.let { index -> turn(index, label(index)) } })
}

/** Renders a text that belongs to no page. The [hint] above it is left out when text is copied. */
fun renderText(markdown: String, hint: String): String =
    screenPage(hint, MarkdownDocument.toHtml(MarkdownDocument.parse(markdown), emptyMap()))

/** A page begins at its mark, which may be within a word. */
private fun Node.markDoubts(isDoubtful: (page: Int, word: Int) -> Boolean) {
    var page = 0
    var word = 0
    for (text in blockNodes().flatMap { it.textNodes() }) {
        text.literal = MARK_OR_WORD.replace(text.literal) { match ->
            if (match.groupValues[1].isNotEmpty()) {
                page = match.pageIndex
                word = 0
                match.value
            } else if (isDoubtful(page, word++)) "$DOUBT_START${match.value}$DOUBT_END" else match.value
        }
    }
}

private val MatchResult.pageIndex: Int get() = groupValues[1].toInt()

/** The script that scrolls to where the page with this [index] begins. */
fun scrollToPage(index: Int): String = "document.getElementById('${anchor(index)}').scrollIntoView()"

private fun anchor(index: Int): String = "page$index"

private fun heading(index: Int, label: PageLabel): String =
    """<p class="page" id="${anchor(index)}"><span>${label.title}</span>${link(PAGE_LINK_SCHEME, index, label.original)}${link(EDIT_LINK_SCHEME, index, label.edit)}</p>"""

private fun link(scheme: String, index: Int, text: String): String = """<a href="$scheme:$index">$text</a>"""

private fun turn(index: Int, label: PageLabel): String =
    """<a class="turn" id="${anchor(index)}" href="$PAGE_LINK_SCHEME:$index" data-place="${BlockPlace(index, 0)}">${label.number}</a>"""

/** Counts the blocks of every page. One that runs over the page break is the first block of the next page, too. */
private fun placesOf(document: Node): Map<Node, BlockPlace> = buildMap {
    var next = BlockPlace(0, 0)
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
    mark { background: #ffdf8a; color: #1b1c1a; border-bottom: 2px dotted #8a5a00; border-radius: 3px; padding: 0 2px }
    blockquote { color: inherit; opacity: .7 }
    .hint { margin: 0 0 16px; font-size: 14px; opacity: .7; user-select: none }
    .page { display: flex; gap: 20px; margin: 24px 0 8px; padding: 12px 0 4px; border-top: 1px solid rgb(128 128 128 / .5);
        font-size: 14px; user-select: none }
    .page span { flex: 1; opacity: .7 }
    .page a { color: inherit; color: light-dark(#00573d, #8fefb5); font-weight: 600; text-decoration: none }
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
