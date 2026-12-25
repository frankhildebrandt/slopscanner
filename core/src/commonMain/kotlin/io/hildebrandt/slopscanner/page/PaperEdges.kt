package io.hildebrandt.slopscanner.page

private const val SAMPLES = 80

/** The top and bottom edge of the paper, wherever some of the table is visible next to it. */
fun LitPage.horizontalEdges(): List<List<LinePoint>> = listOf(
    edge(Side.TOP, width) { it },
    edge(Side.BOTTOM, width) { height - it },
)

/**
 * The [left] and the [right] edge of the paper in a photo that was cut out at its corners. The [cut] is where it has been
 * cut from another page. That line is straight for sure, but tells nothing about the rest of the paper.
 */
class PaperSides(
    private val left: List<LinePoint>, private val right: List<LinePoint>, private val width: Int, val height: Int,
    val cut: List<LinePoint> = emptyList(),
) {
    val known: List<List<LinePoint>> get() = listOf(left, right)

    /** Both edges from corner to corner. In between the paper may be wider than the photo, so that there is no edge. */
    fun betweenCorners(): List<List<LinePoint>> = listOf(left.betweenCorners(0), right.betweenCorners(width))

    private fun List<LinePoint>.betweenCorners(x: Int): List<LinePoint> =
        listOf(LinePoint(0.0, x.toDouble())) + this + LinePoint(height.toDouble(), x.toDouble())
}

/** The left and right edge of the paper, wherever some of the table is visible next to it. There is none next to the fold. */
fun LitPage.verticalEdges() = PaperSides(
    left = if (binding == Binding.LEFT) emptyList() else edge(Side.LEFT, height) { it },
    right = if (binding == Binding.RIGHT) emptyList() else edge(Side.RIGHT, height) { width - it },
    width, height,
    cut = when (binding) {
        Binding.LEFT -> upright(0)
        Binding.RIGHT -> upright(width)
        null -> emptyList()
    },
)

private fun LitPage.upright(x: Int): List<LinePoint> = positions(height).map { LinePoint(it.toDouble(), x.toDouble()) }

private fun positions(length: Int): List<Int> = List(SAMPLES) { it * length / SAMPLES }

private fun LitPage.edge(side: Side, length: Int, place: (depth: Int) -> Int): List<LinePoint> =
    positions(length)
        .map { it to tableDepth(side, it) }
        .filter { (_, depth) -> depth > 0 }
        .map { (position, depth) -> LinePoint(position.toDouble(), place(depth).toDouble()) }
