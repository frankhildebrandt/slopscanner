package io.hildebrandt.slopscanner.page

import kotlin.math.abs
import kotlin.math.roundToInt

private const val ROWS = 200
private const val BLUR_RADIUS = 3

/** How far beside the fold the colors are compared, and how much they differ at least, as a share of the brighter one. */
private const val REACH = 2
private const val MIN_DIFFERENCE = 0.07

/** The part of the fold where an edge has to be visible. Next to a picture or a box it is much less. */
private const val MIN_VISIBLE = 0.5

/** How far the ends of the best line are moved to find an even better one, in pixels. */
private const val REFINEMENT = 8

/**
 * Finds the fold where one page lies on top of the other or is printed in another color up to its edge. It runs through the
 * gap between the texts in one of the [views]. Null if no line stands out.
 */
fun findFoldEdge(photo: Pixels, views: List<SlantedView>): Fold? {
    val edges = FoldEdges(photo.blurredAlong(isUpright = true, BLUR_RADIUS))
    val rough = views.flatMap { view -> view.gap?.map(view::foldAt).orEmpty() }.maxByOrNull(edges::visibility) ?: return null
    return rough.variations(photo.width).maxBy(edges::visibility).takeIf { edges.visibility(it) >= MIN_VISIBLE }
}

/** The same fold and all that end some pixels beside it. */
private fun Fold.variations(width: Int): List<Fold> {
    val moves = (-REFINEMENT..REFINEMENT).sortedBy(::abs).map { it.toFloat() / width }
    return moves.flatMap { top -> moves.map { bottom -> Fold(this.top + top, this.bottom + bottom) } }
}

private class FoldEdges(private val photo: Pixels) {
    /** The part of a line along which the colors on both sides differ. */
    fun visibility(fold: Fold): Double = (0 until ROWS).count { isVisible(fold, it) } / ROWS.toDouble()

    private fun isVisible(fold: Fold, row: Int): Boolean {
        val share = (row + 0.5f) / ROWS
        val x = ((fold.top + (fold.bottom - fold.top) * share) * photo.width).roundToInt()
        if (x - REACH < 0 || x + REACH >= photo.width) return false
        val index = (share * photo.height).toInt() * photo.width + x
        val (left, right) = photo.colors[index - REACH] to photo.colors[index + REACH]
        return CHANNELS.any { differ(left.channel(it), right.channel(it)) }
    }

    private fun differ(a: Int, b: Int): Boolean = abs(a - b) > MIN_DIFFERENCE * maxOf(a, b)
}
