package io.hildebrandt.slopscanner.page

/** How far around a pixel its surroundings reach, and how much more it stands out from them once it is sharpened. */
private const val RADIUS = 6
private const val STRENGTH = 5

/** How bright an image is at every pixel, from 0 to 255 and row by row. Much faster to work on than its colors. */
internal class GrayImage(val width: Int, val height: Int, private val levels: FloatArray) {
    /** Enlarges the image so many times, with smooth transitions. */
    fun enlarged(zoom: Int): GrayImage = stretched(zoom).stretched(zoom)

    /** Lets every pixel stand out more from those around it, so that blurred dots can be told apart. */
    fun sharpened(): GrayImage {
        val surroundings = blurred().blurred()
        return GrayImage(width, height, FloatArray(levels.size) { index ->
            val level = levels[index]
            (level + STRENGTH * (level - surroundings.levels[index])).coerceIn(0f, 255f)
        })
    }

    fun toPixels(): Pixels = Pixels(width, height, IntArray(levels.size) { index ->
        val level = levels[index].toInt()
        opaqueColor(level, level, level)
    })

    /** Makes the rows longer. */
    private fun stretched(zoom: Int): GrayImage = turned(zoom * width) { start, column ->
        val place = ((column + 0.5f) / zoom - 0.5f).coerceIn(0f, width - 1f)
        val left = place.toInt()
        val right = minOf(left + 1, width - 1)
        levels[start + left] + (place - left) * (levels[start + right] - levels[start + left])
    }

    /** Gives every pixel the mean level of those up to [RADIUS] pixels beside it. */
    private fun blurred(): GrayImage {
        val sums = FloatArray(levels.size)
        parallelRows(height) { rows ->
            for (y in rows) {
                var sum = 0f
                for (index in y * width until (y + 1) * width) {
                    sum += levels[index]
                    sums[index] = sum
                }
            }
        }
        return turned(width) { start, column ->
            val first = maxOf(column - RADIUS, 0)
            val last = minOf(column + RADIUS, width - 1)
            val before = if (first == 0) 0f else sums[start + first - 1]
            (sums[start + last] - before) / (last - first + 1)
        }
    }

    /**
     * Calculates rows of a [newWidth] from the [level] at a column of the row that begins at an index. They become
     * columns, so that doing the same twice covers both directions and leaves the image upright.
     */
    private inline fun turned(newWidth: Int, crossinline level: (start: Int, column: Int) -> Float): GrayImage {
        val turned = FloatArray(newWidth * height)
        parallelRows(height) { rows ->
            for (y in rows) for (column in 0 until newWidth) turned[column * height + y] = level(y * width, column)
        }
        return GrayImage(height, newWidth, turned)
    }
}

internal fun Pixels.toGrayImage() = GrayImage(width, height, FloatArray(colors.size) { colors[it].brightness() })
