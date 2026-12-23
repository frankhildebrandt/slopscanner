package io.hildebrandt.slopscanner.page

import android.graphics.Bitmap
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoReader
import io.hildebrandt.slopscanner.recognition.TextLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A page without curves and table edges. */
class FlatPage(val photo: Bitmap, val shape: PageShape)

/** Makes a cropped photo look as if the page had been lying flat on a scanner. */
class PageFlattener(private val reader: PhotoReader) {
    /** A photo that fills the page stays as it is, because there are no lines or paper to go by. */
    suspend fun flatten(photo: Bitmap): FlatPage = withContext(Dispatchers.Default) {
        val pixels = photo.toPixels()
        val ratio = maxOf(photo.width, photo.height).toDouble() / minOf(photo.width, photo.height)
        val light = PaperLight.measure(pixels) ?: return@withContext FlatPage(photo, PageShape(ratio, letterHeight = null))
        val page = LitPage(pixels, light)
        val lines = reader.read(photo).printedLines()
        val straight = pixels.straighten(lines, page)
        PaperLight.measure(straight)?.let { straight.cleanMargins(it) }
        FlatPage(straight.toBitmap(), PageShape(ratio, page.usualLetterHeight(lines)))
    }

    private fun PageReading.printedLines(): List<TextLine> = if (isHandwritten) emptyList() else blocks.flatten()

    private fun LitPage.usualLetterHeight(lines: List<TextLine>): Double? =
        lines.flatMap { it.words }.map { measureLetterHeight(it.box) }.medianOrNull()?.div(maxOf(width, height))
}
