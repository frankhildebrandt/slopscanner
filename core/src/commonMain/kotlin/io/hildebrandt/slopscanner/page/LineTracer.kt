package io.hildebrandt.slopscanner.page

import kotlin.math.abs

/** What leans more than this, in pixels across per pixel along, is meant to be slanted. */
private const val MAX_LEAN = 0.15

/** With more gaps than that, something only looks like a line by chance. */
private const val MIN_COVERAGE = 0.85

/**
 * Follows lines from one side of the page to the other, looking for them at every [step] pixels. They may wander by
 * [maxJump] pixels from one place to the next and be interrupted for [maxGap] pixels, but have to reach [minLength].
 */
class LineTracer(private val step: Int, private val maxJump: Double, private val maxGap: Double, private val minLength: Double) {
    /** The [places] are where across the page there may be a line, at each step along it. */
    fun trace(places: List<List<Double>>): List<List<LinePoint>> {
        val traces = mutableListOf<MutableList<LinePoint>>()
        var open = emptyList<MutableList<LinePoint>>()
        places.forEachIndexed { index, candidates ->
            val along = (index * step).toDouble()
            open = open.filter { along - it.last().along <= maxGap + step }
            val ends = open.toMutableList()
            for (point in candidates.map { LinePoint(along, it) }) {
                val trace = ends.minByOrNull { it.distanceTo(point) }?.takeIf { it.distanceTo(point) <= maxJump }
                if (trace == null) mutableListOf(point).also { traces += it; open = open + listOf(it) }
                else trace.also { ends -= it }.add(point)
            }
        }
        return traces.filter(::isLine)
    }

    private fun List<LinePoint>.distanceTo(next: LinePoint): Double = abs(last().across - next.across)

    private fun isLine(trace: List<LinePoint>): Boolean {
        val length = trace.last().along - trace.first().along
        return length >= minLength && trace.size * step >= MIN_COVERAGE * length &&
            abs(trace.last().across - trace.first().across) <= MAX_LEAN * length
    }
}
