package io.hildebrandt.slopscanner.page

/** The distance in pixels between two places at which a rule is looked at, and how far it may wander in between. */
private const val STEP = 4
private const val MAX_JUMP = 3.0

/** As shares of the length of the page in the direction of the rule. */
private const val MAX_THICKNESS = 0.01
private const val MAX_GAP = 0.01
private const val MIN_LENGTH = 0.1

/** The printed lines that run from left to right, like those of a form or a table. */
fun LitPage.horizontalRules(): List<List<LinePoint>> = traceRules(width, height) { along, across -> isRule(along, across) }

/** The printed lines that run from top to bottom. */
fun LitPage.verticalRules(): List<List<LinePoint>> = traceRules(height, width) { along, across -> isRule(across, along) }

private fun traceRules(length: Int, depth: Int, isRule: (along: Int, across: Int) -> Boolean): List<List<LinePoint>> {
    val strokes = (0 until length step STEP).toList().parallelMap { along ->
        findStrokes(depth, maxThickness = (MAX_THICKNESS * length).toInt()) { isRule(along, it) }
    }
    return LineTracer(STEP, MAX_JUMP, MAX_GAP * length, MIN_LENGTH * length).trace(strokes)
}

/** The middle of every stretch of ink that is not thicker than a rule. */
private fun findStrokes(depth: Int, maxThickness: Int, hasInk: (Int) -> Boolean): List<Double> = buildList {
    var start = -1
    for (place in 0..depth) {
        val isInside = place < depth && hasInk(place)
        if (isInside && start < 0) start = place
        if (!isInside && start >= 0) {
            if (place - start <= maxThickness) add((start + place) / 2.0)
            start = -1
        }
    }
}
