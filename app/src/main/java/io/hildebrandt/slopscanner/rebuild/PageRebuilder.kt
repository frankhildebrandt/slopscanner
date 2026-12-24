package io.hildebrandt.slopscanner.rebuild

import android.graphics.Bitmap
import io.hildebrandt.slopscanner.document.endsInSplitWord
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PaperLight
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.applyLook
import io.hildebrandt.slopscanner.page.toBitmap
import io.hildebrandt.slopscanner.page.parallelMap
import io.hildebrandt.slopscanner.page.toPixels
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.Word
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The accents above the letters are often outside of the box of a word. */
private const val ERASED_MARGIN = 0.25
private const val HYPHEN_REACH = 0.6

/** How far a table may reach beyond the text, as a share of the longer edge of the page. */
private const val MAX_RULE_DISTANCE = 0.04

/** Sets a photographed page again: with real letters, straight lines and nothing else but its pictures. */
class PageRebuilder(fonts: Fonts) {
    private val fonts = fonts
    private val typesetter = Typesetter(fonts)

    /** Whatever cannot be printed as text stays a picture, so that nothing gets lost. */
    suspend fun rebuild(photo: Bitmap, look: PageLook, markdown: String, reading: PageReading): RebuiltPage =
        withContext(Dispatchers.Default) {
            val page = photo.toPixels()
            if (look == PageLook.ORIGINAL) page.applyLook(PageLook.COLOR, PaperLight.measure(page) ?: PaperLight.measureUncropped(page))
            val rules = page.takeRules(reading.words.map { it.box }).filterNot { it.isUpright && it.isBesideOf(reading) }
            val texts = textsOfWords(markdown, reading)
            val lines = reading.blocks.flatten().parallelMap { line ->
                line.words.mapNotNull { word -> page.inkOf(word.printedBox())?.let { SeenWord(word, texts.getValue(word), it) } }.filter { it.text.isNotEmpty() }
            }
            val printed = typesetter.set(lines.filter { it.isNotEmpty() })
            val withWords = Pixels(page.width, page.height, page.colors.copyOf())
            printed.keys.forEach { page.erase(it.place.grown(ERASED_MARGIN), it.ink) }
            val pictures = page.findPictures(unread = reading.words.map { it.box } - printed.keys.map { it.word.box }.toSet())
            val dense = pictures.filter(page::isDense)
            val labels = printed.keys.filter { word -> dense.any { word.place in it } }
            labels.forEach { page.restore(it.place.grown(ERASED_MARGIN), withWords) }
            RebuiltPage(page.width, page.height, pictures.map(page::cutOut), rules, (printed - labels.toSet()).values.toList(), fonts)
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
    return Picture(Pixels(box.width, box.height, part).toBitmap(), box.left, box.top)
}
