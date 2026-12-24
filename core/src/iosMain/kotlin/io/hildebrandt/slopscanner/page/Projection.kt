package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.floor

private const val OPAQUE = 0xFF
private const val ALPHA = 24

/** Maps places in one plane to those in another one that is seen from a different angle. */
internal class Projection(from: List<Corner>, to: List<Corner>) {
    private val factors = solveByElimination(
        from.zip(to).flatMap { (a, b) ->
            listOf(
                doubleArrayOf(a.x, a.y, 1.0, 0.0, 0.0, 0.0, -a.x * b.x, -a.y * b.x, b.x),
                doubleArrayOf(0.0, 0.0, 0.0, a.x, a.y, 1.0, -a.x * b.y, -a.y * b.y, b.y),
            )
        }.toTypedArray(),
    )

    /** How far a place is away from the eye. */
    fun depth(x: Double, y: Double): Double = factors[6] * x + factors[7] * y + 1

    fun x(x: Double, y: Double, depth: Double): Double = (factors[0] * x + factors[1] * y + factors[2]) / depth

    fun y(x: Double, y: Double, depth: Double): Double = (factors[3] * x + factors[4] * y + factors[5]) / depth
}

/** Draws the [image] so that the points [from] come to lie on the points [to]. Its transparent pixels change nothing. */
internal fun Pixels.draw(image: Pixels, from: List<Corner>, to: List<Corner>) {
    val projection = Projection(from = to, to = from)
    parallelRows(height) { rows ->
        for (y in rows) {
            for (x in 0 until width) {
                val (placeX, placeY) = x + 0.5 to y + 0.5
                val depth = projection.depth(placeX, placeY)
                val sourceX = projection.x(placeX, placeY, depth)
                val sourceY = projection.y(placeX, placeY, depth)
                if (sourceX < 0 || sourceY < 0 || sourceX > image.width || sourceY > image.height) continue
                val index = y * width + x
                colors[index] = image.colorAt(sourceX - 0.5, sourceY - 0.5, background = colors[index])
            }
        }
    }
}

/** The mean of the four pixels around a place. Where they are transparent, the [background] shines through. */
private fun Pixels.colorAt(x: Double, y: Double, background: Int): Int {
    val left = floor(x).toInt()
    val top = floor(y).toInt()
    val shareX = (x - left).toFloat()
    val shareY = (y - top).toFloat()
    val columns = left.coerceIn(0, width - 1) to (left + 1).coerceIn(0, width - 1)
    val rows = top.coerceIn(0, height - 1) * width to (top + 1).coerceIn(0, height - 1) * width
    val first = colors[rows.first + columns.first].over(background)
    val second = colors[rows.first + columns.second].over(background)
    val third = colors[rows.second + columns.first].over(background)
    val fourth = colors[rows.second + columns.second].over(background)
    fun mean(channel: Int): Int {
        val above = first.channel(channel) * (1 - shareX) + second.channel(channel) * shareX
        val below = third.channel(channel) * (1 - shareX) + fourth.channel(channel) * shareX
        return (above * (1 - shareY) + below * shareY + 0.5f).toInt()
    }
    return opaqueColor(mean(RED), mean(GREEN), mean(BLUE))
}

private fun Int.over(background: Int): Int = if (channel(ALPHA) == OPAQUE) this else background
