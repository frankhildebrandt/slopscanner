package io.hildebrandt.slopscanner.page

import kotlin.math.pow

/** The part of the longer edge that half a stroke of ordinary writing is wide. */
private const val HALF_STROKES = 400
private const val STRENGTH = 0.8f

/** The darkest pixels of a page are its ink. */
private const val INK_PERCENTILE = 0.01

/** A prime, so that the samples do not all lie in the same few columns. */
private const val SAMPLE_STEP = 17

/**
 * The thin strokes of a page, given how bright its pixels are compared to blank paper. A camera blurs small letters, so
 * they are paler than large ones in the same ink. Areas, large letters and bright letters on a dark ground do not count as
 * strokes.
 */
class Strokes(shares: PaperShares) {
    private val values = shares.values
    private val width = shares.width
    private val height = shares.height
    private val factors = withoutStrokes().also { background ->
        parallelRows(height) { rows ->
            for (index in rows.first * width until (rows.last + 1) * width) {
                background[index] = if (values[index] < background[index]) (values[index] / background[index]).pow(STRENGTH) else 1f
            }
        }
    }

    /** How bright the ink is compared to blank paper, once the strokes are dark. */
    val ink: Float = FloatArray((values.size - 1) / SAMPLE_STEP + 1) { values[it * SAMPLE_STEP] * factors[it * SAMPLE_STEP] }
        .apply { sort() }
        .let { it[(it.size * INK_PERCENTILE).toInt()] }

    /** What the color of a pixel has to be multiplied by, so that a stroke gets as dark as its ink. */
    fun factorAt(index: Int): Float = factors[index]

    /** Fills every dark stroke with the brightness around it. */
    private fun withoutStrokes(): FloatArray {
        val radius = maxOf(width, height) / HALF_STROKES
        val bright = spread(spread(values, radius, isUpright = false, ::maxOf), radius, isUpright = true, ::maxOf)
        return spread(spread(bright, radius, isUpright = false, ::minOf), radius, isUpright = true, ::minOf)
    }

    /** Gives every pixel the value that [choose] prefers among those up to [radius] pixels away in one direction. */
    private inline fun spread(
        values: FloatArray, radius: Int, isUpright: Boolean, crossinline choose: (Float, Float) -> Float,
    ): FloatArray {
        val result = values.copyOf()
        parallelRows(height) { rows ->
            for (y in rows) for (distance in -radius..radius) {
                val source = if (isUpright) (y + distance).coerceIn(0, height - 1) * width else y * width + distance
                val columns = if (isUpright) 0 until width else maxOf(0, -distance) until width - maxOf(0, distance)
                for (x in columns) result[y * width + x] = choose(result[y * width + x], values[source + x])
            }
        }
        return result
    }
}
