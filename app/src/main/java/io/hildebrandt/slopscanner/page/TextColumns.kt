package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.TextLine
import kotlin.math.abs

private const val MIN_LINES = 5

/**
 * Finds lines that start or end below each other, anywhere on the page. Their ends form a line that should
 * be vertical. Neighbours are less than [distance] pixels apart.
 */
fun findColumns(lines: List<TextLine>, distance: Double): List<List<LinePoint>> {
    val starts = lines.map { LinePoint(it.centerY.toDouble(), it.left.toDouble()) }
    val ends = lines.map { LinePoint(it.centerY.toDouble(), it.right.toDouble()) }
    return listOf(starts, ends)
        .flatMap { it.groupNeighbours(distance) }
        .filter { it.size >= MIN_LINES && it.spread() < distance }
}

private fun List<LinePoint>.groupNeighbours(distance: Double): List<List<LinePoint>> {
    val groups = mutableListOf<MutableList<LinePoint>>()
    for (point in sortedBy { it.across }) {
        val group = groups.lastOrNull()?.takeIf { point.across - it.last().across < distance }
        if (group != null) group += point else groups += mutableListOf(point)
    }
    return groups
}

/** Ragged text also has neighbouring ends, but they are spread widely. */
private fun List<LinePoint>.spread(): Double {
    val middle = map { it.across }.median()
    return map { abs(it.across - middle) }.median()
}
