package io.hildebrandt.slopscanner.page

private const val SAMPLES = 80

/** The top and bottom edge of the paper, wherever some of the table is visible next to it. */
fun LitPage.horizontalEdges(): List<List<LinePoint>> = listOf(
    edge(Side.TOP, width) { it },
    edge(Side.BOTTOM, width) { height - it },
)

/** The left and right edge of the paper, wherever some of the table is visible next to it. */
fun LitPage.verticalEdges(): List<List<LinePoint>> = listOf(
    edge(Side.LEFT, height) { it },
    edge(Side.RIGHT, height) { width - it },
)

private fun LitPage.edge(side: Side, length: Int, place: (depth: Int) -> Int): List<LinePoint> =
    (0 until SAMPLES)
        .map { it * length / SAMPLES }
        .map { it to tableDepth(side, it) }
        .filter { (_, depth) -> depth > 0 }
        .map { (position, depth) -> LinePoint(position.toDouble(), place(depth).toDouble()) }
