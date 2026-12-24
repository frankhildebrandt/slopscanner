package io.hildebrandt.slopscanner.page

import kotlin.math.abs

private const val POINTS_PER_MILLIMETER = 72 / 25.4

/** The longer edge of a page without a format in points, the same as for A4. */
private const val FREE_LENGTH = 842.0

/** Up to this difference in shape the photo is just imprecise and gets stretched to the whole sheet. */
private const val MAX_STRETCH = 0.12

/** The paper that a photo of a page is put on. All sizes are in points, seen from the top left. */
class Sheet(val width: Double, val height: Double, photoRatio: Double) {
    private val stretch = photoRatio * height / width
    private val fills = abs(stretch - 1) < MAX_STRETCH

    /** The photo covers the sheet if the shapes are alike. Otherwise it is centered and keeps its shape. */
    val photoWidth = if (fills || stretch > 1) width else width * stretch
    val photoHeight = if (fills || stretch < 1) height else height / stretch
    val left = (width - photoWidth) / 2
    val top = (height - photoHeight) / 2

    companion object {
        /** The sheet for a photo of the given size, turned the same way as the photo. */
        fun of(format: PageFormat?, photoWidth: Int, photoHeight: Int): Sheet {
            val ratio = photoWidth.toDouble() / photoHeight
            val isLandscape = photoWidth > photoHeight
            if (format == null) {
                val scale = FREE_LENGTH / maxOf(photoWidth, photoHeight)
                return Sheet(photoWidth * scale, photoHeight * scale, ratio)
            }
            val short = format.width * POINTS_PER_MILLIMETER
            val long = format.height * POINTS_PER_MILLIMETER
            return if (isLandscape) Sheet(long, short, ratio) else Sheet(short, long, ratio)
        }
    }
}
