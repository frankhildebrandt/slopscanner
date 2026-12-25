package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.Photo

/** A picture and the place of its top left corner. */
class Picture(val image: Photo, val left: Int, val top: Int)

/** A word that begins at [x] on the [baseline]. The [stretch] makes it as wide as in the photo. */
class RebuiltText(
    val text: String,
    val x: Float,
    val baseline: Float,
    val size: Float,
    val stretch: Float,
    val font: Font,
    val color: Int,
)

/** A page that has been set again with real letters. All places are pixels of the photo with this [width] and [height]. */
class RebuiltPage(val width: Int, val height: Int, val pictures: List<Picture>, val rules: List<Rule>, val texts: List<RebuiltText>) {
    /** Makes the longer edge as long as [maxEdge], but never longer than in the photo. */
    fun scaleTo(maxEdge: Int?): Float = if (maxEdge == null) 1f else (maxEdge.toFloat() / maxOf(width, height)).coerceAtMost(1f)
}

/** Prints rebuilt pages: first their pictures, then the lines and the texts on top. */
interface PagePrinter {
    /** A [scale] of 1 makes the page as large as its photo. */
    fun toPhoto(page: RebuiltPage, scale: Float): Photo

    /** Writes a PDF with real text. Each page is put on paper of the given [format]. */
    fun toPdf(pages: List<RebuiltPage>, format: PageFormat?): ByteArray
}
