package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.document.MarkdownBlock
import io.hildebrandt.slopscanner.document.findBlocks
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoExcerpt
import io.hildebrandt.slopscanner.recognition.findExcerpts

/**
 * A [block] of a [page] and what each of its parts looks like in a photo of the given [size] in pixels. The [doubts] are
 * the words of the page that may be wrong here and which ones they were in the recognized text.
 */
class Comparison(
    val page: DocumentPage,
    val block: MarkdownBlock,
    val excerpts: List<PhotoExcerpt>,
    val size: Box,
    private val firstWord: Int,
    private val doubts: Map<Int, Int>,
) {
    val texts: List<String> get() = block.parts.map { it.text }

    /** The words that may be wrong. */
    val doubtfulWords: List<String> get() = doubts.keys.sorted().map { block.words[it - firstWord] }

    /** What is still in doubt on the page once this block has been checked. */
    val otherDoubts: Set<Int> get() = page.doubts - doubts.values.toSet()
}

/** Returns null if the page does not have a block at that [index]. */
fun compare(page: DocumentPage, index: Int, reading: PageReading): Comparison? {
    val blocks = findBlocks(page.markdown)
    val block = blocks.getOrNull(index) ?: return null
    val firstWord = blocks.take(index).sumOf { it.words.size }
    val excerpts = findExcerpts(blocks.flatMap { it.words }, firstWord, block.parts.map { it.words.size }, reading)
    return Comparison(page, block, excerpts, reading.size, firstWord, page.doubtfulBlocks[index].orEmpty())
}
