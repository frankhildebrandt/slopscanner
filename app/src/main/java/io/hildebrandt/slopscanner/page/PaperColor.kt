package io.hildebrandt.slopscanner.page

import android.graphics.Bitmap
import androidx.core.graphics.scale

private const val SAMPLE_EDGE = 200

/** The usual color of the pixels that show paper. */
fun Pixels.paperColor(isPaper: (index: Int) -> Boolean = { true }): Int {
    val paper = colors.filterIndexed { index, _ -> isPaper(index) }
    val (red, green, blue) = CHANNELS.map { channel -> paper.map { it.channel(channel) }.sorted()[paper.size / 2] }
    return opaqueColor(red, green, blue)
}

/** The usual color of the paper in a photo. */
fun Bitmap.paperColor(): Int = scale(SAMPLE_EDGE, SAMPLE_EDGE).toPixels().paperColor()
