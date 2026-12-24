package io.hildebrandt.slopscanner.page

private const val SAMPLES = 80

/** The top and bottom edge of the paper, wherever some of the table is visible next to it. */
fun LitPage.horizontalEdges(): List<List<LinePoint>> = listOf(
    edge(Side.TOP, width) { it },
    edge(Side.BOTTOM, width) { height - it },
)

/** The [left] and the [right] edge of the paper in a photo that was cut out at its corners. */
class PaperSides(private val left: List<LinePoint>, private val right: List<LinePoint>, private val width: Int, val height: Int) {
    val known: List<List<LinePoint>> get() = listOf(left, right)

    /** Both edges from corner to corner. In between the paper may be wider than the photo, so that there is no edge. */
    fun betweenCorners(): List<List<LinePoint>> = listOf(left.betweenCorners(0), right.betweenCorners(width))

    private fun List<LinePoint>.betweenCorners(x: Int): List<LinePoint> =
        listOf(LinePoint(0.0, x.toDouble())) + this + LinePoint(height.toDouble(), x.toDouble())
}

/** The left and right edge of the paper, wherever some of the table is visible next to it. */
fun LitPage.verticalEdges() = PaperSides(
    left = edge(Side.LEFT, height) { it },
    right = edge(Side.RIGHT, height) { width - it },
    width, height,
)

private fun LitPage.edge(side: Side, length: Int, place: (depth: Int) -> Int): List<LinePoint> =
    (0 until SAMPLES)
        .map { it * length / SAMPLES }
        .map { it to tableDepth(side, it) }
        .filter { (_, depth) -> depth > 0 }
        .map { (position, depth) -> LinePoint(position.toDouble(), place(depth).toDouble()) }
