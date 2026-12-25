package io.hildebrandt.slopscanner.page

/** The distance in pixels between two places at which an edge is looked at, and how far it may wander in between. */
private const val STEP = 4
private const val MAX_JUMP = 1.5

/** How many pixels are mixed along an edge, so that the grain of the paper fades, and how far apart the compared colors are. */
private const val BLUR_RADIUS = 6
private const val REACH = 2

/** As a share of the paper. Pale boxes hardly differ from it. */
private const val MIN_DIFFERENCE = 0.04

/** Next to a box there is blank paper, but not next to something inside of a picture. */
private const val MIN_PAPER = 0.9

/** As shares of the length of the page in the direction of the edge. */
private const val MAX_GAP = 0.02
private const val MIN_LENGTH = 0.15

/** So close to the side of a page there is the edge of the paper, of a page beneath it or of the other page of a book. */
private const val BORDER = 0.02

/** Of that many points one is enough to know an edge, or it would count more than whole lines of text. */
private const val THINNING = 5

/** The upper and lower edges of colored boxes and pictures, from left to right. */
fun LitPage.horizontalAreaEdges(): List<List<LinePoint>> =
    traceEdges(blurredAlong(isUpright = false, BLUR_RADIUS), width, height) { along, across -> across * width + along }

/** The left and right edges of colored boxes and pictures, from top to bottom, but not those of the paper. */
fun LitPage.verticalAreaEdges(): List<List<LinePoint>> =
    traceEdges(blurredAlong(isUpright = true, BLUR_RADIUS), height, width) { along, across -> along * width + across }
        .filterNot { it.isAtBorder(width) }

/** Edges at which it gets darker are followed on their own, because those at which it gets brighter belong to something else. */
private fun traceEdges(brightness: FloatArray, length: Int, depth: Int, index: (along: Int, across: Int) -> Int): List<List<LinePoint>> =
    listOf(1, -1).flatMap { direction ->
        val places = (0 until length step STEP).toList().parallelMap { along ->
            findSteps(depth) { direction * brightness.stepAt(index(along, it - REACH), index(along, it + REACH)) }
        }
        LineTracer(STEP, MAX_JUMP, MAX_GAP * length, MIN_LENGTH * length).trace(places)
    }.map { edge -> edge.filterIndexed { index, _ -> index % THINNING == 0 } }

private fun List<LinePoint>.isAtBorder(width: Int): Boolean =
    any { it.across < BORDER * width || it.across > (1 - BORDER) * width }

/** How much brighter it is at the index [after] than at the one [before], if either of them is paper. */
private fun FloatArray.stepAt(before: Int, after: Int): Float =
    if (maxOf(this[before], this[after]) < MIN_PAPER) 0f else this[after] - this[before]

/** The places where the [difference] is larger than next to them. */
private fun findSteps(depth: Int, difference: (Int) -> Float): List<Double> {
    val differences = FloatArray(depth) { if (it in REACH until depth - REACH) difference(it) else 0f }
    return (1 until depth - 1)
        .filter { differences[it] >= MIN_DIFFERENCE && differences[it] >= differences[it - 1] && differences[it] > differences[it + 1] }
        .map { it + peakOffset(differences[it - 1], differences[it], differences[it + 1]) }
}

/** Where between the pixels a parabola through three neighbours has its peak. */
private fun peakOffset(before: Float, peak: Float, after: Float): Double = (before - after) / (2.0 * (before - 2 * peak + after))
