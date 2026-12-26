package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.page.BLUE
import io.hildebrandt.slopscanner.page.GREEN
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.RED
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** How many pixels a tap may miss the line. */
internal const val FINGER = 14

/** The surroundings of a tap that tell the color next to the line, in fingers. */
private const val SURROUNDINGS = 4

/** The share of the pixels under a finger that differ most from their surroundings and so belong to the line. */
private const val LINE_SHARE = 0.07

/** How much brighter or darker counts, compared with another hue. The light on a photo is rarely even. */
private const val BRIGHTNESS_WEIGHT = 0.35f

/** A pixel is on the line if its color is not further away than this share of the half way to the surroundings. */
private const val MAX_DIFFERENCE = 0.6f

/** The largest gap between two dashes in pixels, and what crossing it costs. */
private const val MAX_GAP = 9f
private const val GAP_COST = 8f
private const val GAP_STEP_COST = 3f

/** What a pixel costs that is far away from everything with the color of the line. */
private const val OUTSIDE_COST = 90f

/** A color without its light: the shares of red and green, and a little of the brightness. */
private class Tone(val red: Float, val green: Float, val light: Float) {
    fun distanceTo(other: Tone): Float {
        val dr = red - other.red
        val dg = green - other.green
        val dl = light - other.light
        return sqrt(dr * dr + dg * dg + dl * dl)
    }
}

/** The color of a line. Everything that is less than [reach] away from it looks more like the line than like the map. */
private class LineTone(val tone: Tone, val reach: Float)

private fun toneOf(color: Int): Tone {
    val total = color.channel(RED) + color.channel(GREEN) + color.channel(BLUE) + 1f
    return Tone(3 * color.channel(RED) / total, 3 * color.channel(GREEN) / total, BRIGHTNESS_WEIGHT * ln(total / 100))
}

/** What every pixel of a map costs on the way along the line whose color is learned at the [taps]. */
internal class LineCosts(private val map: Pixels, taps: List<Corner>, checkActive: () -> Unit) {
    private val costs: FloatArray

    init {
        val lines = taps.map { checkActive(); learn(it) }
        // Reuse the differences for the final costs, saving one float per pixel.
        costs = FloatArray(map.colors.size) { index ->
            if (index % 4096 == 0) checkActive()
            val tone = toneOf(map.colors[index])
            lines.minOf { tone.distanceTo(it.tone) / it.reach }
        }
        val gaps = distancesTo(map.width, map.height, checkActive) { costs[it] <= MAX_DIFFERENCE }
        for (index in costs.indices) {
            costs[index] = when {
                gaps[index] == 0f -> 1 + costs[index]
                gaps[index] <= MAX_GAP -> GAP_COST + GAP_STEP_COST * gaps[index]
                else -> OUTSIDE_COST
            }
        }
    }

    operator fun get(index: Int): Float = costs[index]

    /** The pixel of the line that was probably meant by a [tap]. */
    fun nearestOnLine(tap: Corner): Corner {
        val candidates = map.around(tap, FINGER).map { index -> Corner((index % map.width).toDouble(), (index / map.width).toDouble()) to costs[index] }
        return candidates.minBy { (place, cost) -> cost + hypot(place.x - tap.x, place.y - tap.y) / FINGER }.first
    }

    private fun learn(tap: Corner): LineTone {
        val ground = map.around(tap, SURROUNDINGS * FINGER).map { toneOf(map.colors[it]) }.middle()
        val near = map.around(tap, FINGER).map { toneOf(map.colors[it]) }.sortedByDescending { it.distanceTo(ground) }
        val line = near.take((near.size * LINE_SHARE).roundToInt().coerceAtLeast(1)).middle()
        return LineTone(line, maxOf(line.distanceTo(ground) / 2, Float.MIN_VALUE))
    }
}

/** The indices of all pixels in a square around a [place]. */
private fun Pixels.around(place: Corner, reach: Int): List<Int> {
    val x = place.x.roundToInt().coerceIn(0, width - 1)
    val y = place.y.roundToInt().coerceIn(0, height - 1)
    val columns = maxOf(x - reach, 0)..minOf(x + reach, width - 1)
    return (maxOf(y - reach, 0)..minOf(y + reach, height - 1)).flatMap { row -> columns.map { row * width + it } }
}

private fun List<Tone>.middle() = Tone(middle { it.red }, middle { it.green }, middle { it.light })

private fun List<Tone>.middle(value: (Tone) -> Float): Float = map(value).sorted()[size / 2]
