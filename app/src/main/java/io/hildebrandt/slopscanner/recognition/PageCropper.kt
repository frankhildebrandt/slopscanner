package io.hildebrandt.slopscanner.recognition

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale
import io.hildebrandt.slopscanner.page.Binding
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.TextLean
import io.hildebrandt.slopscanner.page.findBookPage
import io.hildebrandt.slopscanner.page.paperColor
import io.hildebrandt.slopscanner.page.toPixels
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Edges are searched in a small copy, which is faster and hides fine texture. */
private const val SEARCH_EDGE = 600.0

/** Where in a photo a page is, and what is painted over it if some of the table shows between its corners. */
class PageCut(val corners: PageCorners, private val heightToWidth: Double, private val cover: Bitmap? = null) {
    /** Cuts the page out and corrects the perspective. */
    fun cutOut(photo: Bitmap): Bitmap = photo.warp(corners, heightToWidth).also { page ->
        if (cover != null) page.drawPage(cover, corners * (cover.width.toDouble() / photo.width))
    }
}

/** Finds a page that lies on a table. Null if there is no clear one. */
suspend fun findPageCut(photo: Bitmap): PageCut? = withContext(Dispatchers.Default) {
    val copy = photo.smallCopy()
    findPage(copy)?.let { page ->
        PageCut(
            corners = page.outline * (photo.width.toDouble() / copy.width),
            heightToWidth = page.outline.heightToWidth(copy.width, copy.height),
            cover = page.isTable?.let(copy::coverOf),
        )
    }
}

/**
 * Finds the page of a book by the text on it. The [binding] is where the photo was cut from the other page, if
 * it was. Null if there is no text.
 */
suspend fun findBookPageCut(photo: Bitmap, reading: PageReading, binding: Binding?, isCropped: Boolean): PageCut? =
    withContext(Dispatchers.Default) {
        val copy = photo.smallCopy()
        val scale = copy.width.toDouble() / photo.width
        val text = reading.textBox()?.times(scale) ?: return@withContext null
        val page = findBookPage(copy, text, TextLean(reading.blocks.flatten(), scale), binding, isCropped)
        val middle = when (binding) {
            Binding.LEFT -> Corner(0.0, copy.height / 2.0)
            Binding.RIGHT -> Corner(copy.width.toDouble(), copy.height / 2.0)
            null -> Corner(copy.width / 2.0, copy.height / 2.0)
        }
        val photoWidth = if (binding == null) copy.width else 2 * copy.width
        PageCut(page * (1 / scale), page.heightToWidth(photoWidth, copy.height, middle))
    }

private fun Bitmap.smallCopy(): Pixels {
    val scale = SEARCH_EDGE / maxOf(width, height)
    return scale((width * scale).roundToInt(), (height * scale).roundToInt()).toPixels()
}

/** Has the usual color of the paper wherever the photo shows the table, and is transparent elsewhere. */
private fun Pixels.coverOf(isTable: BooleanArray): Bitmap {
    val paper = paperColor { !isTable[it] }
    val cover = IntArray(colors.size) { if (isTable[it]) paper else Color.TRANSPARENT }
    return Bitmap.createBitmap(cover, width, height, Bitmap.Config.ARGB_8888)
}
