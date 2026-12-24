package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.TextLine
import kotlin.math.abs

private const val MIN_LINES = 5

/** How far a column may lean, in pixels to the right per pixel down. */
private val LEANS = (0..60).flatMap { listOf(it * 0.0015, it * -0.0015) }

/** By how much a leaning column has to be larger than an upright one, as a share of all points. A few always line up by chance. */
private const val MIN_GAIN = 0.2
private const val SMALL_LEAN = 0.003

/**
 * Finds lines that start or end below each other, anywhere on the page. Their ends form a line that should
 * be vertical, but leans if the photo was taken at an angle. Neighbours are less than [distance] pixels apart.
 */
fun findColumns(lines: List<TextLine>, distance: Double): List<List<LinePoint>> {
    val starts = lines.map { LinePoint(it.centerY.toDouble(), it.left.toDouble()) }
    val ends = lines.map { LinePoint(it.centerY.toDouble(), it.right.toDouble()) }
    return listOf(starts, ends).flatMap { it.groupColumns(distance) }
}

/**
 * Tries out which lean gives the largest column. A leaning one falls apart into small ones if seen as upright, and an
 * indented line passes for its neighbour.
 */
private fun List<LinePoint>.groupColumns(distance: Double): List<List<LinePoint>> =
    LEANS.map { it to groupNeighbours(distance / 2, it) }
        .maxByOrNull { (lean, columns) -> (columns.maxOfOrNull { it.size } ?: 0) - MIN_GAIN * size * (abs(lean) / SMALL_LEAN).coerceAtMost(1.0) }
        ?.second.orEmpty()

private fun List<LinePoint>.groupNeighbours(distance: Double, lean: Double): List<List<LinePoint>> {
    fun LinePoint.upright() = across - lean * along
    val groups = mutableListOf<MutableList<LinePoint>>()
    for (point in sortedBy { it.upright() }) {
        val group = groups.lastOrNull()?.takeIf { point.upright() - it.first().upright() < distance }
        if (group != null) group += point else groups += mutableListOf(point)
    }
    return groups.filter { it.size >= MIN_LINES }
}
