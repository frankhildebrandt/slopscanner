package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.TextLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A page without curves and table edges. */
class FlatPage(val photo: Photo, val shape: PageShape)

/** Makes a cropped photo look as if the page had been lying flat on a scanner. */
class PageFlattener {
    /**
     * A photo that fills the page stays as it is, because there are no lines or paper to go by. If the page is bent,
     * [onBend] is told so before it is straightened. It is known to be straight at its [binding]. If it [followsLines], even
     * crumpled paper gets flat.
     */
    suspend fun flatten(
        photo: Photo, reading: PageReading, binding: Binding?, followsLines: Boolean, onBend: suspend (ShiftGrid) -> Unit,
    ): FlatPage = withContext(Dispatchers.Default) {
        val pixels = photo.toPixels()
        val ratio = maxOf(photo.width, photo.height).toDouble() / minOf(photo.width, photo.height)
        val light = PaperLight.measure(pixels) ?: return@withContext FlatPage(photo, PageShape(ratio, letterHeight = null))
        val page = LitPage(pixels, light, binding)
        val lines = reading.blocks.flatten()
        val bend = (if (followsLines) page.findWarp(lines) else null) ?: page.findBend(lines)
        if (bend != null) onBend(bend.toGrid(pixels.width, pixels.height))
        val straight = if (bend == null) pixels else pixels.straightened(bend)
        straight.cleanMargins(PaperLight.measure(straight) ?: light)
        FlatPage(straight.toPhoto(), PageShape(ratio, page.usualLetterHeight(reading.printedLines())))
    }

    /** The size of handwriting tells nothing about the size of the paper. */
    private fun PageReading.printedLines(): List<TextLine> = if (isHandwritten) emptyList() else blocks.flatten()

    private fun LitPage.usualLetterHeight(lines: List<TextLine>): Double? =
        lines.flatMap { it.words }.map { measureLetterHeight(it.box) }.medianOrNull()?.div(maxOf(width, height))
}
