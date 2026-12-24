package io.hildebrandt.slopscanner.document

import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.Node
import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.AttributeProvider
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer

private const val NO_BREAK_SPACE = "\u00A0"
private val GAP_BEFORE_UNIT = Regex("""(?<=\d) (?=(?:[€$£%]|EUR\b))""")

/** Converts between Markdown, its syntax tree and HTML, with one shared set of extensions. */
object MarkdownDocument {
    private val extensions = listOf(TablesExtension.create())
    private val parser = Parser.builder().extensions(extensions).includeSourceSpans(IncludeSourceSpans.BLOCKS).build()
    private val markdownRenderer = MarkdownRenderer.builder().extensions(extensions).build()

    fun parse(markdown: String): Node = parser.parse(markdown)

    fun render(document: Node): String = markdownRenderer.render(document).trim()

    /** Renders a printable page. Raw HTML in the Markdown is shown as text, line breaks are kept. */
    fun toHtmlPage(markdown: String): String = htmlPage(toHtml(parse(markdown), emptyMap()))

    /**
     * Marks every node that has one with its [places], as an attribute named data-place. Amounts stay on one
     * line with their currency.
     */
    fun toHtml(document: Node, places: Map<Node, Any>): String {
        val attributes = AttributeProvider { node, _, attributes ->
            places[node]?.let { attributes["data-place"] = it.toString() }
        }
        return htmlRenderer().attributeProviderFactory { attributes }.build().render(document).replace(GAP_BEFORE_UNIT, NO_BREAK_SPACE)
    }

    private fun htmlRenderer() = HtmlRenderer.builder()
        .extensions(extensions)
        .escapeHtml(true)
        .sanitizeUrls(true)
        .softbreak("<br>")

    /** Wraps rendered content. The [style] is added to the usual one. */
    fun htmlPage(body: String, style: String = ""): String = """
        <!doctype html>
        <html>
        <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <style>$PAGE_STYLE$style</style>
        </head>
        <body>$body</body>
        </html>
    """.trimIndent()
}

private const val PAGE_STYLE = """
    body { font: 16px/1.5 sans-serif; margin: 16px; color: #1b1b1b; background: #fff; overflow-wrap: break-word }
    h1, h2, h3, h4, h5, h6 { line-height: 1.25; margin: 1.2em 0 .4em; break-after: avoid }
    table { border-collapse: collapse; margin: 1em 0 }
    th, td { border: 1px solid #999; padding: 4px 10px; text-align: left }
    tr { break-inside: avoid }
    blockquote { border-left: 3px solid #bbb; margin-left: 0; padding-left: 12px; color: #555 }
    pre { white-space: pre-wrap }
"""
