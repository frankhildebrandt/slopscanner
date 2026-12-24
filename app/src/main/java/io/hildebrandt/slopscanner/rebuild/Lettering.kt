package io.hildebrandt.slopscanner.rebuild

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

/** Large enough to measure a word exactly, although its bounds are whole numbers. */
private const val MEASURED_SIZE = 1000f

/** How far the letters may be off, in pixels, and the empty space around them for that. */
private const val SHIFT = 2
private const val MARGIN = SHIFT + 1

/** Prints a text in a font, to compare it with the letters in the photo. */
class Lettering(private val text: String, private val fonts: Fonts, private val font: Font) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.LINEAR_TEXT_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        hinting = Paint.HINTING_OFF
        typeface = fonts[font]
        fontFeatureSettings = NO_LIGATURES
        textSize = MEASURED_SIZE
    }
    private val bounds = Rect().also { paint.getTextBounds(text, 0, text.length, it) }

    /** Where the ink of the text is at a font size of 1, seen from the start of its baseline. */
    val left = bounds.left / MEASURED_SIZE
    val width = bounds.width() / MEASURED_SIZE
    val bottom = bounds.bottom / MEASURED_SIZE

    /** The font size at which the text is as wide as the letters in the photo. A single digit says more by its height. */
    fun sizeOf(ink: WordInk): Float =
        if (text.length < MIN_LETTERS) ink.box.height * MEASURED_SIZE / bounds.height() else ink.box.width / width

    /** How well the text covers the letters in the photo, from 0 to 1. */
    fun similarityTo(ink: WordInk): Float {
        val printed = print(ink)
        val (columns, rows) = canvasSize(ink)
        val seen = FloatArray(printed.size)
        for (index in ink.coverage.indices) {
            seen[(index / ink.box.width + MARGIN) * columns + index % ink.box.width + MARGIN] = ink.coverage[index]
        }
        val first = seen.blurred(columns, rows)
        val second = printed.blurred(columns, rows)
        return (-SHIFT..SHIFT).maxOf { y -> (-SHIFT..SHIFT).maxOf { x -> overlap(first, second, y * columns + x) } }
    }

    private fun print(ink: WordInk): FloatArray {
        val (columns, rows) = canvasSize(ink)
        val size = ink.box.width / width
        val image = createBitmap(columns, rows)
        paint.textSize = size
        Canvas(image).drawText(text, MARGIN - left * size, MARGIN - bounds.top / MEASURED_SIZE * size, paint)
        return image.alphas()
    }

    private fun canvasSize(ink: WordInk): Pair<Int, Int> {
        val height = (bounds.height() / MEASURED_SIZE * ink.box.width / width).roundToInt()
        return ink.box.width + 2 * MARGIN to maxOf(ink.box.height, height) + 2 * MARGIN
    }
}

private fun Bitmap.alphas(): FloatArray {
    val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    return FloatArray(pixels.size) { (pixels[it] ushr 24) / 255f }
}

/** Every pixel becomes the mean of those around it. All of them together have a sum of 1. */
private fun FloatArray.blurred(columns: Int, rows: Int): FloatArray {
    fun ofThree(index: Int) = this[index - 1] + this[index] + this[index + 1]
    val result = FloatArray(size)
    for (y in 1 until rows - 1) {
        for (index in y * columns + 1 until (y + 1) * columns - 1) {
            result[index] = ofThree(index - columns) + ofThree(index) + ofThree(index + columns)
        }
    }
    val sum = result.sum().coerceAtLeast(1f)
    return FloatArray(size) { result[it] / sum }
}

private fun overlap(first: FloatArray, second: FloatArray, shift: Int): Float {
    var sum = 0f
    for (index in maxOf(0, -shift) until minOf(first.size, first.size - shift)) sum += minOf(first[index], second[index + shift])
    return sum
}
