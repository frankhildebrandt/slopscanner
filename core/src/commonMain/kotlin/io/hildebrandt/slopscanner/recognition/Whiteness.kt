package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.BLUE
import io.hildebrandt.slopscanner.page.CHANNELS
import io.hildebrandt.slopscanner.page.GREEN
import io.hildebrandt.slopscanner.page.PaperLight
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.RED
import io.hildebrandt.slopscanner.page.channel

/** The whiteness of every pixel from 0 to 255, row by row. */
class Whiteness(val width: Int, val height: Int, private val values: IntArray) {
    operator fun get(index: Int): Int = values[index]

    /** Null outside of the photo. */
    fun at(point: Corner): Int? {
        val (x, y) = point
        return if (x < 0 || y < 0 || x >= width || y >= height) null else values[y.toInt() * width + x.toInt()]
    }

    /** The value that best separates a dark from a bright group of pixels (Otsu's method). */
    fun threshold(): Int {
        val histogram = IntArray(256).also { counts -> values.forEach { counts[it]++ } }
        val total = histogram.withIndex().sumOf { (value, count) -> value.toDouble() * count }
        var darkCount = 0
        var darkSum = 0.0
        return histogram.indices.maxBy { value ->
            darkCount += histogram[value]
            darkSum += value.toDouble() * histogram[value]
            val brightCount = values.size - darkCount
            if (darkCount == 0 || brightCount == 0) return@maxBy 0.0
            val difference = darkSum / darkCount - (total - darkSum) / brightCount
            darkCount.toDouble() * brightCount * difference * difference
        }
    }
}

/**
 * Takes the darkest color channel, because a wooden table may be bright but is never as white as paper.
 * If the [light] is known, shadows are removed.
 */
fun Pixels.toWhiteness(light: PaperLight?): Whiteness {
    val whiteness = IntArray(colors.size)
    val paper = FloatArray(width * CHANNELS.size) { 255f }
    for (y in 0 until height) {
        light?.readRow(y, width, paper)
        for (x in 0 until width) {
            val color = colors[y * width + x]
            val red = color.channel(RED) / paper[x * CHANNELS.size]
            val green = color.channel(GREEN) / paper[x * CHANNELS.size + 1]
            val blue = color.channel(BLUE) / paper[x * CHANNELS.size + 2]
            whiteness[y * width + x] = (minOf(red, green, blue, 1f) * 255).toInt()
        }
    }
    return Whiteness(width, height, whiteness)
}
