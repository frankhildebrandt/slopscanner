package io.hildebrandt.slopscanner.ui.document

import io.hildebrandt.slopscanner.document.MarkdownBlock
import io.hildebrandt.slopscanner.document.findBlocks
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoExcerpt
import io.hildebrandt.slopscanner.recognition.findExcerpts

/** A [block] of a [page] and what each of its parts looks like in a photo of the given [size] in pixels. */
class Comparison(val page: DocumentPage, val block: MarkdownBlock, val excerpts: List<PhotoExcerpt>, val size: Box) {
    val texts: List<String> get() = block.parts.map { it.text }
}

/** Returns null if the page does not have a block at that [index]. */
fun compare(page: DocumentPage, index: Int, reading: PageReading): Comparison? {
    val blocks = findBlocks(page.markdown)
    val block = blocks.getOrNull(index) ?: return null
    val excerpts = findExcerpts(blocks.flatMap { it.words }, blocks.take(index).sumOf { it.words.size }, block.parts.map { it.words.size }, reading)
    return Comparison(page, block, excerpts, reading.size)
}
