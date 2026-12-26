package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.BLUE
import io.hildebrandt.slopscanner.page.CHANNELS
import io.hildebrandt.slopscanner.page.GREEN
import io.hildebrandt.slopscanner.page.PaperLight
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.RED
import io.hildebrandt.slopscanner.page.channel
import kotlin.math.exp
import kotlin.math.ln

/** The light is compared at places that are this part of the photo apart. */
private const val FADING_STEPS = 10
private const val SAMPLE_STEP = 3

/** The whiteness of every pixel from 0 to 255, row by row. */
class Whiteness(val width: Int, val height: Int, private val values: IntArray) {
    operator fun get(index: Int): Int = values[index]

    /** Null outside of the photo. */
    fun at(point: Corner): Int? {
        val (x, y) = point
        return if (x < 0 || y < 0 || x >= width || y >= height) null else values[y.toInt() * width + x.toInt()]
    }

    /** The value that best separates a dark from a bright group of the pixels [above] another value (Otsu's method). */
    fun threshold(above: Int = -1): Int {
        val histogram = IntArray(256).also { counts -> values.forEach { if (it > above) counts[it]++ } }
        val pixelCount = histogram.sum()
        val total = histogram.withIndex().sumOf { (value, count) -> value.toDouble() * count }
        var darkCount = 0
        var darkSum = 0.0
        return histogram.indices.maxBy { value ->
            darkCount += histogram[value]
            darkSum += value.toDouble() * histogram[value]
            val brightCount = pixelCount - darkCount
            if (darkCount == 0 || brightCount == 0) return@maxBy 0.0
            val difference = darkSum / darkCount - (total - darkSum) / brightCount
            darkCount.toDouble() * brightCount * difference * difference
        }
    }

    /**
     * The same photo in a light that does not fade from one side to the other. Most places are of the same material as the
     * ones not far from them, so the usual difference between the two is due to the light.
     */
    fun withoutFading(): Whiteness {
        val across = fading(1, 0)
        val down = fading(0, 1)
        return Whiteness(width, height, IntArray(values.size) { index ->
            val change = across * (index % width - width / 2) + down * (index / width - height / 2)
            (values[index] * exp(-change)).toInt().coerceIn(0, 255)
        })
    }

    /** How much brighter it gets with every pixel in a direction, as a logarithm. */
    private fun fading(x: Int, y: Int): Double {
        val distance = maxOf(width, height) / FADING_STEPS
        val changes = buildList {
            for (row in 0 until height - y * distance step SAMPLE_STEP) for (column in 0 until width - x * distance step SAMPLE_STEP) {
                val near = values[row * width + column]
                val far = values[(row + y * distance) * width + column + x * distance]
                add(ln((far + 1.0) / (near + 1.0)))
            }
        }
        return changes.sorted()[changes.size / 2] / distance
    }
}

/**
 * Takes the darkest color channel, because a wooden table may be bright but is never as white as paper.
 * If the [light] is known, shadows are removed.
 */
fun Pixels.toWhiteness(light: PaperLight?): Whiteness = measure(light) { red, green, blue -> minOf(red, green, blue, 1f) }

/** The opposite of whiteness. A green board is as dark as its brightest color channel. */
fun Pixels.toDarkness(light: PaperLight?): Whiteness = measure(light) { red, green, blue -> 1 - minOf(maxOf(red, green, blue), 1f) }

/** Goes by how bright each channel of a pixel is compared to paper in this [light]. */
private inline fun Pixels.measure(light: PaperLight?, share: (red: Float, green: Float, blue: Float) -> Float): Whiteness {
    val values = IntArray(colors.size)
    val paper = FloatArray(width * CHANNELS.size) { 255f }
    for (y in 0 until height) {
        light?.readRow(y, width, paper)
        for (x in 0 until width) {
            val color = colors[y * width + x]
            val red = color.channel(RED) / paper[x * CHANNELS.size]
            val green = color.channel(GREEN) / paper[x * CHANNELS.size + 1]
            val blue = color.channel(BLUE) / paper[x * CHANNELS.size + 2]
            values[y * width + x] = (share(red, green, blue) * 255).toInt()
        }
    }
    return Whiteness(width, height, values)
}
