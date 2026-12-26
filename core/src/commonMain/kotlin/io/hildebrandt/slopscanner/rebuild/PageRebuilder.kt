package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.document.endsInSplitWord
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PaperLight
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.applyLook
import io.hildebrandt.slopscanner.page.isDarkBoard
import io.hildebrandt.slopscanner.page.parallelMap
import io.hildebrandt.slopscanner.page.swapLight
import io.hildebrandt.slopscanner.page.toPhoto
import io.hildebrandt.slopscanner.page.toPixels
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.Word
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val HYPHEN_REACH = 0.6

/** How far a table may reach beyond the text, as a share of the longer edge of the page. */
private const val MAX_RULE_DISTANCE = 0.04

/** Sets a photographed page again: with real letters, straight lines and nothing else but its pictures. */
class PageRebuilder(private val fonts: Fonts) {
    private val typesetter = Typesetter(fonts)

    /**
     * Whatever cannot be printed as text stays a picture, so that nothing gets lost. Only what the user has deleted from
     * the [recognized] text disappears.
     */
    suspend fun rebuild(photo: Photo, look: PageLook, markdown: String, recognized: String, reading: PageReading): RebuiltPage =
        withContext(Dispatchers.Default) {
            val page = photo.toPixels()
            if (look == PageLook.ORIGINAL) {
                if (page.isDarkBoard()) page.swapLight()
                page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page) ?: PaperLight.measureUncropped(page))
            }
            val rules = page.takeRules(reading.words.map { it.box }).filterNot { it.isUpright && it.isBesideOf(reading) }
            val texts = textsOfWords(markdown, recognized, reading)
            val textsBefore = textsOfWords(recognized, recognized, reading)
            val (deleted, kept) = reading.words.partition { texts.getValue(it).isEmpty() }
            val lines = reading.blocks.flatten().parallelMap { line ->
                (line.words - deleted.toSet()).mapNotNull { word ->
                    page.inkOf(word.printedBox())?.let { ink -> compare(word, ink, textsBefore.getValue(word), texts.getValue(word)) }
                }
            }
            val printed = typesetter.set(lines.filter { it.isNotEmpty() })
            deleted.forEach { page.wipe(it.printedBox()) }
            val withWords = Pixels(page.width, page.height, page.colors.copyOf())
            printed.keys.forEach { page.erase(it.place.grown(ERASED_MARGIN), it.ink) }
            val pictures = page.findPictures(unread = kept.map { it.box } - printed.keys.map { it.word.box }.toSet())
            val dense = pictures.filter(page::isDense)
            val labels = printed.keys.filter { word -> !word.isReplaced && dense.any { word.place in it } }
            labels.forEach { page.restore(it.place.grown(ERASED_MARGIN), withWords) }
            RebuiltPage(page.width, page.height, pictures.map(page::cutOut), rules, (printed - labels.toSet()).values.toList())
        }

    /** A changed text is either a correction, which looks more like the photo than what was there [before], or something new. */
    private fun compare(word: Word, ink: WordInk, before: String, text: String): SeenWord {
        fun similarity(text: String) = Lettering(text, fonts, Font(FontFamily.ARIAL, word.emphasis)).similarityTo(ink)
        val isNew = before != text && before.isNotEmpty() && similarity(before) > similarity(text)
        return SeenWord(word, if (isNew) before else text, ink, print = text)
    }
}

/** The hyphen of a split word is often outside of its box. */
private fun Word.printedBox(): Box =
    if (endsInSplitWord(text)) box.copy(right = box.right + (box.height * HYPHEN_REACH).toInt()) else box

/** The edge of another page looks like a line, too. */
private fun Rule.isBesideOf(reading: PageReading): Boolean {
    val text = reading.textBox() ?: return false
    val distance = MAX_RULE_DISTANCE * maxOf(reading.size.width, reading.size.height)
    return across < text.left - distance || across > text.right + distance
}

private operator fun Box.contains(other: Box) =
    other.left >= left && other.top >= top && other.right <= right && other.bottom <= bottom

/** Takes this part from another version of the page. */
private fun Pixels.restore(part: Box, source: Pixels) {
    for (y in part.top.coerceAtLeast(0) until part.bottom.coerceAtMost(height)) {
        for (x in part.left.coerceAtLeast(0) until part.right.coerceAtMost(width)) colors[y * width + x] = source.colors[y * width + x]
    }
}

private fun Pixels.cutOut(box: Box): Picture {
    val part = IntArray(box.width * box.height) { colors[(box.top + it / box.width) * width + box.left + it % box.width] }
    return Picture(Pixels(box.width, box.height, part).toPhoto(), box.left, box.top)
}
