package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.TextLine

private const val MIN_WORDS = 3
private const val MIN_LINES = 8

/**
 * How much the [lines] of text lean, in pixels down per pixel to the right, on a copy of the photo with this [scale]. In a photo taken at an angle this
 * changes from the top to the bottom. A few lines are not enough to tell how, so they share one lean.
 */
class TextLean(lines: List<TextLine>, scale: Double) {
    private val leans = lines.filter { it.words.size >= MIN_WORDS }.map { Lean(it.centerY * scale, it.lean()) }.sortedBy { it.y }
    private val upper = leans.take(if (leans.size < MIN_LINES) leans.size else leans.size / 2).middle()
    private val lower = leans.takeLast(if (leans.size < MIN_LINES) leans.size else leans.size / 2).middle()

    fun at(y: Double): Double =
        if (upper.y == lower.y) upper.lean else upper.lean + (lower.lean - upper.lean) * (y - upper.y) / (lower.y - upper.y)

    private class Lean(val y: Double, val lean: Double)

    private fun List<Lean>.middle(): Lean = Lean(map { it.y }.medianOrNull() ?: 0.0, map { it.lean }.medianOrNull() ?: 0.0)

    /** The slope of the line that fits the middles of the words best. */
    private fun TextLine.lean(): Double {
        val points = words.map { (it.box.left + it.box.right) / 2.0 to (it.box.top + it.box.bottom) / 2.0 }
        val x = points.map { it.first }.average()
        val y = points.map { it.second }.average()
        return points.sumOf { (it.first - x) * (it.second - y) } / points.sumOf { (it.first - x) * (it.first - x) }.coerceAtLeast(1.0)
    }
}
