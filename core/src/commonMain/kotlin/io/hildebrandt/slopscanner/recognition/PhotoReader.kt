package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.parallelMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Finds printed words with their position and emphasis. */
class PhotoReader(private val locator: TextLocator) : TextLocator {
    /** Finds out where the text is. That is all it takes to straighten a page and faster than reading it for good. */
    override suspend fun locate(photo: Photo): PageReading = withContext(Dispatchers.Default) { locator.locate(photo) }

    /** Reads the text of a page for good, in the right order and with its emphasis and all of its hyphens. */
    suspend fun read(photo: Photo): PageReading = withContext(Dispatchers.Default) {
        val reading = locate(photo)
        val blocks = (sortColumns(reading.blocks) ?: reading.blocks.sortRows()).map { lines -> lines.map { it.withHyphen(photo) } }
        val detector = EmphasisDetector(photo.measureInks(blocks.flatten().flatMap { it.words }))
        reading.copy(blocks = blocks.map { lines -> lines.map { it.with(detector.detect(it.words)) } })
    }

    private fun Photo.measureInks(words: List<Word>): Map<Word, Ink> =
        words.parallelMap { word -> measureInk(word.box)?.let { word to it } }.filterNotNull().toMap()

    private fun TextLine.withHyphen(photo: Photo): TextLine {
        val last = words.last()
        val isMissing = words.size > 1 && last.text.last().isLetter() && photo.hasHyphenAfter(last.box)
        return if (isMissing) with(words.dropLast(1) + last.copy(text = last.text + "-")) else this
    }
}
