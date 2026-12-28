package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.hypot
import kotlin.math.roundToInt

/** The start, at least one place on the line that tells its color, and the end. */
internal const val MIN_TAPS = 3

/** The line of a route on a photo, one part from each tap to the next. */
internal data class TracedLine(val legs: List<List<Corner>>) {
    val points: List<Corner> = legs.flatten()
}

/** Follows a line on a map from tap to tap. Nothing about it is known but that it has about the same color at each tap between the ends. */
internal fun traceLine(map: Pixels, taps: List<Corner>, checkActive: () -> Unit = {}): TracedLine {
    require(taps.size >= MIN_TAPS) { "A line needs $MIN_TAPS taps" }
    val between = taps.subList(1, taps.lastIndex)
    val costs = LineCosts(map, between, checkActive)
    val stops = listOf(taps.first()) + between.map(costs::nearestOnLine) + taps.last()
    return TracedLine(stops.zipWithNext { start, end -> map.wayBetween(start, end, costs, checkActive) })
}

private fun Pixels.wayBetween(start: Corner, end: Corner, costs: LineCosts, checkActive: () -> Unit): List<Corner> {
    var visited = 0
    val way = cheapestWay(colors.size, indexOf(start), indexOf(end)) { index, visit ->
        if (visited++ % 4096 == 0) checkActive()
        for (y in maxOf(index / width - 1, 0)..minOf(index / width + 1, height - 1)) {
            for (x in maxOf(index % width - 1, 0)..minOf(index % width + 1, width - 1)) {
                val next = y * width + x
                if (next != index) visit(next, costs[next] * hypot((x - index % width).toFloat(), (y - index / width).toFloat()))
            }
        }
    }
    return way.map { Corner((it % width).toDouble(), (it / width).toDouble()) }
}

private fun Pixels.indexOf(place: Corner): Int =
    place.y.roundToInt().coerceIn(0, height - 1) * width + place.x.roundToInt().coerceIn(0, width - 1)
