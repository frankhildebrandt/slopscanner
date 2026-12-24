package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.TextLine
import kotlin.math.abs

private const val MIN_LINES = 5

/** How far a margin may lean between two lines, in pixels to the side per pixel down. */
private const val MAX_LEAN = 0.12

/** How far apart two lines of a margin may be, as a share of the height of all lines. */
private const val MAX_GAP = 0.15

/**
 * Follows the starts and the ends of the [lines] down the page, whichever way they go. That way it finds margins that
 * zigzag, which fall apart as columns, but also mixes in some lines that do not belong there. Lines may
 * be moved to the side by the [tolerance] in pixels.
 */
fun findMargins(lines: List<TextLine>, tolerance: Double): List<List<LinePoint>> {
    val maxGap = MAX_GAP * (lines.maxOfOrNull { it.centerY } ?: 0)
    return listOf(TextLine::left, TextLine::right)
        .flatMap { side -> followMargins(lines.map { LinePoint(it.centerY.toDouble(), side(it).toDouble()) }, tolerance, maxGap) }
        .filter { it.size >= MIN_LINES }
}

private fun followMargins(points: List<LinePoint>, tolerance: Double, maxGap: Double): List<List<LinePoint>> {
    val margins = mutableListOf<MutableList<LinePoint>>()
    for (point in points.sortedBy { it.along }) {
        val margin = margins
            .filter { it.last().isAbove(point, tolerance, maxGap) }
            .minByOrNull { abs(point.across - it.last().across) }
        if (margin != null) margin += point else margins += mutableListOf(point)
    }
    return margins
}

private fun LinePoint.isAbove(next: LinePoint, tolerance: Double, maxGap: Double): Boolean {
    val distance = next.along - along
    return distance > 0 && distance < maxGap && abs(next.across - across) <= tolerance + MAX_LEAN * distance
}
