package io.hildebrandt.slopscanner.page

private const val MIN_POINTS = 20

/** Letters are folded once in the middle or twice at the thirds, but never exactly there. As shares of the height. */
private val MIDDLES = listOf(0.46, 0.48, 0.5, 0.52, 0.54)
private val FIRST_THIRDS = listOf(0.28, 0.3, 0.32, 0.34, 0.36, 0.38)
private val SECOND_THIRDS = listOf(0.61, 0.63, 0.65, 0.67, 0.69, 0.71)
private val FOLDINGS = MIDDLES.map { listOf(it) } + FIRST_THIRDS.flatMap { first -> SECOND_THIRDS.map { listOf(first, it) } }

/** Lines that are straighter than this without creases have none, or none that anybody can see. */
private const val MIN_MISFIT = 0.2

/** How much of the misfit may be left with creases. Even without any, a few more factors always remove some of it. */
private const val MAX_REMAINING_MISFIT = 0.45

/**
 * Finds the bend of a letter that stands up at its folds. There the paper is closer to the camera and looks wider, so
 * the [margins] of its text zigzag, and so do its [edges]. Returns null if they do not, or if a bend of the [smooth]
 * shape explains them almost as well.
 */
fun findCreasedBend(margins: List<List<LinePoint>>, edges: PaperSides, smooth: BendShape, tolerance: Double): Bend? {
    if ((margins + edges.known).sumOf { it.size } < MIN_POINTS) return null
    val lines = margins + edges.betweenCorners()
    val misfit = Bend.closest(lines, edges.height, smooth, tolerance).misfit(lines, tolerance)
    if (misfit < MIN_MISFIT) return null
    return FOLDINGS.mapNotNull { Bend.fit(lines, edges.height, smooth.copy(creases = it), tolerance) }
        .minByOrNull { it.misfit(lines, tolerance) }
        ?.takeIf { it.misfit(lines, tolerance) < MAX_REMAINING_MISFIT * misfit }
}
