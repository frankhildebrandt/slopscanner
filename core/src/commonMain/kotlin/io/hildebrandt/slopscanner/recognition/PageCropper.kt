package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Binding
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.TRANSPARENT
import io.hildebrandt.slopscanner.page.TextLean
import io.hildebrandt.slopscanner.page.findBookPage
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.paperColor
import io.hildebrandt.slopscanner.page.scaled
import io.hildebrandt.slopscanner.page.toPhoto
import io.hildebrandt.slopscanner.page.toPixels
import io.hildebrandt.slopscanner.page.width
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Edges are searched in a small copy, which is faster and hides fine texture. */
private const val SEARCH_EDGE = 600

/** Where in a photo a page is, and what is painted over it if some of the table shows between its corners. */
class PageCut(val corners: PageCorners, private val heightToWidth: Double, private val cover: Photo? = null) {
    /** Cuts the page out and corrects the perspective. */
    fun cutOut(photo: Photo): Photo = photo.warp(corners, heightToWidth).also { page ->
        if (cover != null) page.drawPage(cover, corners * (cover.width.toDouble() / photo.width))
    }
}

/** Finds a page that lies on a table. Null if there is no clear one. */
suspend fun findPageCut(photo: Photo): PageCut? = withContext(Dispatchers.Default) {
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
suspend fun findBookPageCut(photo: Photo, reading: PageReading, binding: Binding?, isCropped: Boolean): PageCut? =
    withContext(Dispatchers.Default) {
        val copy = photo.smallCopy()
        val scale = copy.width.toDouble() / photo.width
        val words = reading.blocks.flatten().flatMap { it.words }.map { it.box * scale }.ifEmpty { return@withContext null }
        val page = findBookPage(copy, words, TextLean(reading.blocks.flatten(), scale), binding, isCropped)
        val middle = when (binding) {
            Binding.LEFT -> Corner(0.0, copy.height / 2.0)
            Binding.RIGHT -> Corner(copy.width.toDouble(), copy.height / 2.0)
            null -> Corner(copy.width / 2.0, copy.height / 2.0)
        }
        val photoWidth = if (binding == null) copy.width else 2 * copy.width
        PageCut(page * (1 / scale), page.heightToWidth(photoWidth, copy.height, middle))
    }

/** A copy whose longest edge has the length of [edge]. */
fun Photo.smallCopy(edge: Int = SEARCH_EDGE): Pixels {
    val scale = edge.toDouble() / maxOf(width, height)
    return scaled((width * scale).roundToInt(), (height * scale).roundToInt()).toPixels()
}

/** Has the usual color of the paper wherever the photo shows the table, and is transparent elsewhere. */
private fun Pixels.coverOf(isTable: BooleanArray): Photo {
    val paper = paperColor { !isTable[it] }
    return Pixels(width, height, IntArray(colors.size) { if (isTable[it]) paper else TRANSPARENT }).toPhoto()
}
