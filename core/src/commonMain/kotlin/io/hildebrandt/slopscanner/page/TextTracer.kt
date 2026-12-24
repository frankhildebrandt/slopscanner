package io.hildebrandt.slopscanner.page

/** All of these are multiples of the usual height of a capital letter. */
private const val STEP = 0.5
private const val STRIP = 3.0
private const val WINDOW = 0.2
private const val MIN_DISTANCE = 0.7
private const val MAX_JUMP = 0.2
private const val MAX_GAP = 2.0
private const val MIN_LENGTH = 2.5

/** By how much more of a strip has to be covered with ink just above a line of text than below it. */
private const val MIN_CONTRAST = 0.08

/**
 * Follows the lines that the letters stand on, using nothing but the ink. The recognizer only knows where a line of text
 * begins and ends, but not what happens in between. Letters are about [letterHeight] pixels high.
 */
fun LitPage.traceText(letterHeight: Double): List<List<LinePoint>> {
    val step = (STEP * letterHeight).toInt().coerceAtLeast(1)
    val baselines = (0 until width step step).toList().parallelMap { findBaselines(it, letterHeight) }
    return LineTracer(step, MAX_JUMP * letterHeight, MAX_GAP * letterHeight, MIN_LENGTH * letterHeight).trace(baselines)
}

/** The rows in a strip around the column [x] where a lot of ink ends abruptly. */
private fun LitPage.findBaselines(x: Int, letterHeight: Double): List<Double> {
    val reach = (STRIP * letterHeight / 2).toInt()
    val columns = (x - reach).coerceAtLeast(0) until (x + reach).coerceAtMost(width)
    val ink = IntArray(height + 1)
    for (y in 0 until height) ink[y + 1] = ink[y] + columns.count { isInk(it, y) }
    val window = (WINDOW * letterHeight).toInt().coerceAtLeast(2)
    val steps = IntArray(height + 1) { if (it < window || it > height - window) 0 else 2 * ink[it] - ink[it - window] - ink[it + window] }
    val minStep = MIN_CONTRAST * window * 2 * reach
    val distance = (MIN_DISTANCE * letterHeight).toInt()
    return steps.indices.filter { y -> steps[y] >= minStep && steps.isPeak(y, distance) }.map { it.toDouble() }
}

/** Whether nothing within the [distance] is larger. Of several equal values the first one is the peak. */
private fun IntArray.isPeak(index: Int, distance: Int): Boolean =
    (index - distance until index).none { it >= 0 && this[it] >= this[index] } &&
        (index + 1..index + distance).none { it < size && this[it] > this[index] }
