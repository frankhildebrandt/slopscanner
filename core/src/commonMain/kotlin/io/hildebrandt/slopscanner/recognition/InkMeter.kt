package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.colorsIn
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.width
import kotlin.math.hypot
import kotlin.math.roundToInt

/** How a word is drawn: the mean stroke width in pixels and the slant, which is 0 for upright text. */
data class Ink(val strokeWidth: Double, val slant: Double)

/** Shares of dark and light pixels in a word box that are taken as pure ink and pure paper. */
private const val INK_QUANTILE = 0.03
private const val PAPER_QUANTILE = 0.85
private const val MIN_CONTRAST = 30
private const val NOISE_LEVEL = 0.15f

private const val SLANT_STEP = 0.05
private val SLANT_STEPS = -4..9

/** Measures the ink of the word in [box], or returns null if there is hardly any contrast. */
fun Photo.measureInk(box: Box): Ink? {
    val left = box.left.coerceIn(0, width - 1)
    val top = box.top.coerceIn(0, height - 1)
    val columns = box.right.coerceAtMost(width) - left
    val rows = box.bottom.coerceAtMost(height) - top
    if (columns < 2 || rows < 2) return null
    val pixels = colorsIn(Box(left, top, left + columns, top + rows))
    return measureInk(IntArray(pixels.size) { pixels[it].brightness() }, columns)
}

/** Measures dark writing on light paper, given as rows of [columns] brightness values. */
internal fun measureInk(brightness: IntArray, columns: Int): Ink? {
    val sorted = brightness.sortedArray()
    val ink = sorted[(sorted.size * INK_QUANTILE).toInt()]
    val paper = sorted[(sorted.size * PAPER_QUANTILE).toInt()]
    if (paper - ink < MIN_CONTRAST) return null
    val coverage = FloatArray(brightness.size) { index ->
        ((paper - brightness[index]).toFloat() / (paper - ink)).coerceIn(0f, 1f).takeIf { it >= NOISE_LEVEL } ?: 0f
    }
    return Ink(strokeWidth(coverage, columns), slant(coverage, columns))
}

/**
 * The area of the ink divided by half the length of its outline. Unlike the length of dark runs in a row,
 * this does not take the horizontal bars of letters like F for thick strokes.
 */
private fun strokeWidth(coverage: FloatArray, columns: Int): Double {
    var area = 0.0
    var outline = 0.0
    for (index in 0 until coverage.size - columns) {
        area += coverage[index]
        if (index % columns < columns - 1) {
            outline += hypot(coverage[index + 1] - coverage[index], coverage[index + columns] - coverage[index])
        }
    }
    return if (outline > 0) 2 * area / outline else 0.0
}

/** Tilts the word back step by step. Its stems line up in the fewest columns at the true slant. */
private fun slant(coverage: FloatArray, columns: Int): Double =
    SLANT_STEPS.map { it * SLANT_STEP }.maxBy { slant ->
        val rows = coverage.size / columns
        val margin = rows
        val profile = DoubleArray(columns + 2 * margin)
        for (index in coverage.indices) {
            val shift = (rows / 2.0 - index / columns) * slant
            profile[margin + (index % columns - shift).roundToInt()] += coverage[index].toDouble()
        }
        profile.sumOf { it * it }
    }

internal fun Int.brightness(): Int = ((this shr 16 and 0xFF) * 3 + (this shr 8 and 0xFF) * 6 + (this and 0xFF)) / 10
