package io.hildebrandt.slopscanner.page

private const val MIN_POINTS = 20

/** Letters are folded once in the middle or twice at the thirds, but never exactly there. As shares of the height. */
private val MIDDLES = listOf(0.46, 0.48, 0.5, 0.52, 0.54)
private val FIRST_THIRDS = listOf(0.28, 0.3, 0.32, 0.34, 0.36, 0.38)
private val SECOND_THIRDS = listOf(0.61, 0.63, 0.65, 0.67, 0.69, 0.71)
private val FOLDINGS = MIDDLES.map { listOf(it) } + FIRST_THIRDS.flatMap { first -> SECOND_THIRDS.map { listOf(first, it) } }

/**
 * The side of a page that lies on a table may curl one way at the top and another way at the bottom. In the middle of the
 * page the curl is not just something in between, because the page also rises towards the fold.
 */
private val CURVE = BendShape(degree = 3, changes = 2)

/** Lines that are straighter than this if only tilted are neither creased nor curved, or not so that anybody can see it. */
private const val MIN_MISFIT = 0.2

/** How much of the misfit may be left. Even on a flat page, a few more factors always remove some of it. */
private const val MAX_REMAINING_MISFIT = 0.45

/** Creases also come close to a curve, so they have to fit better than one by this factor. */
private const val MAX_CREASED_MISFIT = 0.8

/**
 * Finds the bend of paper that is not just seen at an angle. A letter may stand up at its folds. There it is closer to the
 * camera and looks wider, so the [margins] of its text zigzag, and so do its [edges]. The sides of other pages curl. Returns
 * null if neither is so, or if a bend of the [tilted] shape explains the lines almost as well. The sides of colored [areas]
 * help to find the bend, but may all be in a flat part of the page, so they do not tell whether there is one. It is no
 * larger than [maxSize].
 */
fun findUnevenBend(
    margins: List<List<LinePoint>>, areas: List<List<LinePoint>>, edges: PaperSides, tilted: BendShape, tolerance: Double, maxSize: Double,
): Bend? {
    if ((margins + edges.known).sumOf { it.size } < MIN_POINTS) return null
    val lines = margins + edges.betweenCorners()
    val known = lines + areas + listOf(edges.cut).filter { it.isNotEmpty() }
    val misfit = Bend.closest(known, edges.height, tilted, tolerance).misfit(lines, tolerance)
    if (misfit < MIN_MISFIT) return null
    fun best(shapes: List<BendShape>): Bend? = shapes.mapNotNull { Bend.fit(known, edges.height, it, tolerance) }
        .filter { it.size <= maxSize }
        .minByOrNull { it.misfit(lines, tolerance) }
        ?.takeIf { it.misfit(lines, tolerance) < MAX_REMAINING_MISFIT * misfit }
    val curved = best(listOf(CURVE))
    val creased = best(FOLDINGS.map { tilted.copy(creases = it) }) ?: return curved
    return curved?.takeIf { creased.misfit(lines, tolerance) > MAX_CREASED_MISFIT * it.misfit(lines, tolerance) } ?: creased
}
