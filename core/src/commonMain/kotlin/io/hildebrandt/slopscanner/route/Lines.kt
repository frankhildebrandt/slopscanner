package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner

/** The length of a line from point to point. */
internal fun List<Corner>.length(): Double = zipWithNext { a, b -> a.distanceTo(b) }.sum()

/** Points on the line that all have the same distance from each other, except for the last one. */
internal fun List<Corner>.evenly(step: Double): List<Corner> {
    if (size < 2) return this
    val points = mutableListOf(first())
    var missing = step
    for ((start, end) in zipWithNext()) {
        val length = start.distanceTo(end)
        var at = missing
        while (at < length) {
            points += start + (end - start) * (at / length)
            at += step
        }
        missing = at - length
    }
    return points + last()
}
