package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.opaqueColor
import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.hypot
import kotlin.math.roundToInt

internal val ROUTE_RED = opaqueColor(200, 40, 50)
internal val ROAD_BLACK = opaqueColor(30, 30, 30)
internal val RIVER_BLUE = opaqueColor(60, 110, 200)

/** A map on slightly uneven paper. Lines are drawn on top of each other in the order in which they are added. */
internal class PaintedMap(private val width: Int = 400, private val height: Int = 300) {
    private val colors = IntArray(width * height) { index -> (index * 7919 % 13).let { opaqueColor(225 + it, 228 + it, 205 + it) } }

    /** Draws a line that is [thickness] pixels wide. With a [dash], it has gaps that are as long as that. */
    fun line(points: List<Corner>, color: Int = ROUTE_RED, thickness: Double = 5.0, dash: Double? = null) = apply {
        var way = 0.0
        val steps = points.evenly(0.5)
        for ((a, b) in steps.zipWithNext()) {
            if (dash == null || (way / dash).toInt() % 2 == 0) dot(a, color, thickness / 2)
            way += a.distanceTo(b)
        }
    }

    fun toPixels() = Pixels(width, height, colors)

    private fun dot(center: Corner, color: Int, radius: Double) {
        val reach = radius.roundToInt() + 1
        for (y in center.y.roundToInt() - reach..center.y.roundToInt() + reach) for (x in center.x.roundToInt() - reach..center.x.roundToInt() + reach) {
            if (x in 0 until width && y in 0 until height && hypot(x - center.x, y - center.y) <= radius) colors[y * width + x] = color
        }
    }
}

/** Points from pairs of numbers: x and y in turn. */
internal fun way(vararg numbers: Int): List<Corner> = numbers.toList().chunked(2).map { (x, y) -> Corner(x.toDouble(), y.toDouble()) }

/** The largest distance from any point of this line to the [other] one. */
internal fun List<Corner>.distanceTo(other: List<Corner>): Double = other.evenly(1.0).let { points -> maxOf { place -> points.minOf(place::distanceTo) } }
