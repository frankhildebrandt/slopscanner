package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box

/** The rows above and below a baseline that are compared, as a share of the height of the word. */
private const val WINDOW = 0.1

/** How far the search goes beyond the box of a word, as a share of its height. */
private const val SEARCH_MARGIN = 0.2

/** The smallest number of dark pixels in a row that is not just noise. */
private const val MIN_INK = 2

/**
 * The row that most letters of a word stand on, which is where its ink ends abruptly. The recognizer is
 * less exact, for example it treats slightly tilted lines as horizontal.
 */
fun LitPage.findBaseline(word: Box): Double {
    val rows = rowsAround(word)
    val ink = rows.map { countInk(word, it) }
    val window = (word.height * WINDOW).toInt().coerceAtLeast(2)
    val steps = ink.windowed(2 * window) { it.take(window).sum() - it.drop(window).sum() }
    val steepest = steps.indices.maxByOrNull { steps[it] } ?: return word.bottom.toDouble()
    return (rows.first + steepest + window).toDouble()
}

/** The height of the tall letters of a word above the baseline. It hardly depends on the typeface. */
fun LitPage.measureLetterHeight(word: Box): Double {
    val top = rowsAround(word).firstOrNull { countInk(word, it) >= MIN_INK } ?: word.top
    return findBaseline(word) - top
}

private fun LitPage.rowsAround(word: Box): IntRange {
    val margin = (word.height * SEARCH_MARGIN).toInt()
    return (word.top - margin).coerceAtLeast(0) until (word.bottom + margin).coerceAtMost(height)
}

private fun LitPage.countInk(word: Box, row: Int): Int =
    (word.left.coerceAtLeast(0) until word.right.coerceAtMost(width)).count { isInk(it, row) }
