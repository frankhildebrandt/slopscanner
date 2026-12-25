package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** The size of a cell in meters on the ground. Large areas get larger cells, so that there are never more than this many. */
private const val CELL_SIZE = 8.0
private const val MAX_CELLS = 3_000_000

/** Tells for every place how far it is to the nearest of the [trails], which are lines on the flat map. */
internal class TrailMap(trails: List<List<Corner>>) {
    private val west = trails.minOf { trail -> trail.minOf { it.x } }
    private val south = trails.minOf { trail -> trail.minOf { it.y } }
    private val groundScale = Corner(west, south).groundScale
    private val cell: Double
    private val width: Int
    private val height: Int
    private val distances: FloatArray

    init {
        val spanX = trails.maxOf { trail -> trail.maxOf { it.x } } - west
        val spanY = trails.maxOf { trail -> trail.maxOf { it.y } } - south
        cell = maxOf(CELL_SIZE / groundScale, sqrt(spanX * spanY / MAX_CELLS))
        width = (spanX / cell).toInt() + 2
        height = (spanY / cell).toInt() + 2
        val hasTrail = BooleanArray(width * height)
        for (trail in trails) for ((start, end) in trail.zipWithNext()) {
            val steps = ceil(maxOf(abs(end.x - start.x), abs(end.y - start.y)) / cell).toInt().coerceAtLeast(1)
            for (step in 0..steps) {
                val place = start + (end - start) * (step.toDouble() / steps)
                hasTrail[row(place.y) * width + column(place.x)] = true
            }
        }
        distances = distancesTo(width, height) { hasTrail[it] }
    }

    /** The distance in meters on the ground, but not more than [limit]. */
    fun distanceAt(x: Double, y: Double, limit: Float): Float {
        val column = column(x)
        val row = row(y)
        if (column !in 0 until width || row !in 0 until height) return limit
        return minOf(distances[row * width + column] * (cell * groundScale).toFloat(), limit)
    }

    private fun column(x: Double) = ((x - west) / cell).roundToInt()

    private fun row(y: Double) = ((y - south) / cell).roundToInt()
}
