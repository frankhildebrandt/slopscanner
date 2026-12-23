package io.hildebrandt.slopscanner.document

import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.Node
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer

const val PAGE_LINK_SCHEME = "page"

/** Converts between Markdown, its syntax tree and HTML, with one shared set of extensions. */
object MarkdownDocument {
    private val extensions = listOf(TablesExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val markdownRenderer = MarkdownRenderer.builder().extensions(extensions).build()
    private val htmlRenderer = HtmlRenderer.builder()
        .extensions(extensions)
        .escapeHtml(true)
        .sanitizeUrls(true)
        .softbreak("<br>")
        .build()

    fun parse(markdown: String): Node = parser.parse(markdown)

    fun render(document: Node): String = markdownRenderer.render(document).trim()

    /** Renders a printable page. Raw HTML in the Markdown is shown as text, line breaks are kept. */
    fun toHtmlPage(markdown: String): String = htmlPage(toHtml(markdown))

    /**
     * Renders the [pages] below each other. Each begins with a link to its index, like page:0, which is
     * left out when text is copied.
     */
    fun toHtmlPages(pages: List<String>, linkLabel: (Int) -> String): String = htmlPage(
        pages.withIndex().joinToString("\n") { (index, markdown) ->
            """<a class="page" href="$PAGE_LINK_SCHEME:$index">${linkLabel(index)}</a>""" + toHtml(markdown)
        },
    )

    private fun toHtml(markdown: String): String = htmlRenderer.render(parse(markdown))

    private fun htmlPage(body: String): String = """
        <!doctype html>
        <html>
        <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <style>$PAGE_STYLE</style>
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
    .page { display: block; margin: 24px 0 8px; padding: 12px 0 4px; border-top: 1px solid #ccc; color: #555;
        font-size: 14px; text-align: right; text-decoration: none; user-select: none }
    .page:first-child { margin-top: 0; border-top: none }
"""
