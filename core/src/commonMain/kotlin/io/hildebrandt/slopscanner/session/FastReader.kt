package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.document.MarkdownDocument
import io.hildebrandt.slopscanner.document.findDoubts
import io.hildebrandt.slopscanner.document.plainWords
import io.hildebrandt.slopscanner.document.transferEmphasis
import io.hildebrandt.slopscanner.page.Fold
import io.hildebrandt.slopscanner.page.suggestFold
import io.hildebrandt.slopscanner.page.toPixels
import io.hildebrandt.slopscanner.recognition.PageLayout
import io.hildebrandt.slopscanner.recognition.PageMargins
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.PhotoReader
import io.hildebrandt.slopscanner.recognition.findMargins
import io.hildebrandt.slopscanner.recognition.findReadingPosition
import io.hildebrandt.slopscanner.recognition.recognizable
import io.hildebrandt.slopscanner.recognition.restoreSpanishMarks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path

/** Reads pages without the language model and remembers where their words are, because that takes a moment. */
class FastReader(private val loader: PhotoLoader, private val reader: PhotoReader) {
    private val readings = mutableMapOf<Path, PageReading>()

    suspend fun readingOf(page: DocumentPage): PageReading =
        readings.getOrPut(page.original) { reader.read(loader.load(page.photo)) }

    /** The formatted text of a page without what is printed in its [margins]. */
    suspend fun readText(page: DocumentPage, margins: PageMargins): String {
        val blocks = readingOf(page).blocks.map { it - margins.lines }.filter { it.isNotEmpty() }
        val markdown = withContext(Dispatchers.Default) {
            restoreSpanishMarks(MarkdownDocument.render(PageLayout(blocks).toDocument()))
        }
        return addEmphasis(page, markdown)
    }

    /** The words of the text that may be wrong. There are none if that goes for the whole page. */
    suspend fun findDoubts(page: DocumentPage, markdown: String): Set<Int> {
        val reading = readingOf(page)
        return if (reading.isUncertain) emptySet() else withContext(Dispatchers.Default) { findDoubts(markdown, reading.words) }
    }

    /** Compares the pages that have been read so far. */
    fun findMargins(pages: List<DocumentPage>): List<PageMargins> = findMargins(pages.map { readings[it.original] })

    /** Handwriting is left alone, because its slant and stroke width mean nothing. */
    suspend fun addEmphasis(page: DocumentPage, markdown: String): String {
        val reading = readingOf(page)
        if (reading.isHandwritten) return markdown
        return withContext(Dispatchers.Default) { transferEmphasis(markdown, reading.words) }
    }

    /** Where the photo of an open book is probably best split. */
    suspend fun suggestFold(page: DocumentPage): Fold {
        val photo = withContext(Dispatchers.Default) { loader.load(page.uncut).recognizable() }
        val lines = reader.locate(photo).blocks.flatten()
        return withContext(Dispatchers.Default) { suggestFold(photo.toPixels(), lines) }
    }

    /** Where in the photo an unfinished text ends, from 0 at the top to 1 at the bottom. Null if unknown. */
    suspend fun findPosition(page: DocumentPage, markdown: String): Float? {
        val reading = readingOf(page)
        return withContext(Dispatchers.Default) { findReadingPosition(plainWords(markdown), reading) }
    }

    /** Has to be called when a page is deleted, because a new one may get the same file. */
    fun forget(original: Path) {
        readings.remove(original)
    }
}
