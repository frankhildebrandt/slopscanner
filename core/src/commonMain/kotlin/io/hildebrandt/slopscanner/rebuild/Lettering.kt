package io.hildebrandt.slopscanner.rebuild

import kotlin.math.roundToInt

/** How far the letters may be off, in pixels, and the empty space around them for that. */
private const val SHIFT = 2
private const val MARGIN = SHIFT + 1

/** Prints a text in a font, to compare it with the letters in the photo. */
class Lettering(private val text: String, private val fonts: Fonts, private val font: Font) {
    private val bounds = fonts.boundsOf(text, font)
    val left: Float get() = bounds.left
    val width: Float get() = bounds.width
    val bottom: Float get() = bounds.bottom

    /** The font size at which the text is as wide as the letters in the photo. A single digit says more by its height. */
    fun sizeOf(ink: WordInk): Float =
        if (text.length < MIN_LETTERS) ink.box.height / bounds.height else ink.box.width / width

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
        return fonts.print(text, font, Placement(MARGIN - left * size, MARGIN - bounds.top * size, size, columns, rows))
    }

    private fun canvasSize(ink: WordInk): Pair<Int, Int> {
        val height = (bounds.height * ink.box.width / width).roundToInt()
        return ink.box.width + 2 * MARGIN to maxOf(ink.box.height, height) + 2 * MARGIN
    }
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
