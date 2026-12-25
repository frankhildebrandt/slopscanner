package io.hildebrandt.slopscanner.page

/** The strip along each edge, as a share of the page, in which the table may show. */
const val MAX_TABLE_DEPTH = 0.05

/** Anything darker than this share of the paper is not paper. */
private const val MIN_PAPER = 0.8f

/** Anything darker than this share of the paper is ink. */
private const val MAX_INK = 0.6f
private const val MAX_RULE = 0.82f

enum class Side { TOP, BOTTOM, LEFT, RIGHT }

/**
 * A page together with the color that blank paper would have at each of its pixels. On the side of its [binding] it has been
 * cut from the other page.
 */
class LitPage(private val page: Pixels, light: PaperLight, val binding: Binding? = null) {
    val width = page.width
    val height = page.height

    private val paper = IntArray(page.colors.size).also { colors ->
        parallelRows(height) { rows ->
            val row = FloatArray(width * CHANNELS.size)
            for (y in rows) {
                light.readRow(y, width, row)
                for (x in 0 until width) {
                    val pixel = x * CHANNELS.size
                    colors[y * width + x] = opaqueColor(row[pixel].toInt(), row[pixel + 1].toInt(), row[pixel + 2].toInt())
                }
            }
        }
    }

    /**
     * How many pixels of the table are visible at a [position] along a side. Something that reaches further
     * into the page than the table could is a picture and does not count.
     */
    fun tableDepth(side: Side, position: Int): Int {
        val maxDepth = (MAX_TABLE_DEPTH * if (side == Side.TOP || side == Side.BOTTOM) height else width).toInt()
        return (0 until maxDepth).firstOrNull { isPaper(index(side, position, it)) } ?: 0
    }

    /** Replaces the first pixels from the edge by blank paper. */
    fun paint(side: Side, position: Int, depth: Int) {
        for (distance in 0 until depth) index(side, position, distance).let { page.colors[it] = paper[it] }
    }

    /** How bright each pixel is compared to blank paper, mixed with its neighbours in one direction. */
    fun blurredAlong(isUpright: Boolean, radius: Int): FloatArray {
        val blurred = page.blurredAlong(isUpright, radius)
        return FloatArray(paper.size) { blurred.colors[it].brightness() / paper[it].brightness() }
    }

    fun isInk(x: Int, y: Int): Boolean = isDarker(x, y, MAX_INK)

    /** Printed lines may be gray or thinner than a pixel. */
    fun isRule(x: Int, y: Int): Boolean = isDarker(x, y, MAX_RULE)

    private fun isDarker(x: Int, y: Int, share: Float): Boolean =
        page.colors[y * width + x].channel(GREEN) < share * paper[y * width + x].channel(GREEN)

    private fun isPaper(index: Int): Boolean =
        CHANNELS.all { page.colors[index].channel(it) >= MIN_PAPER * paper[index].channel(it) }

    private fun index(side: Side, position: Int, distance: Int): Int = when (side) {
        Side.TOP -> distance * width + position
        Side.BOTTOM -> (height - 1 - distance) * width + position
        Side.LEFT -> position * width + distance
        Side.RIGHT -> position * width + width - 1 - distance
    }
}
