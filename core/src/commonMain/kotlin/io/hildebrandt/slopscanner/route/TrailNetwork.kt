package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.ceil

/** The largest step on a trail, in meters on the flat map. */
private const val STEP = 20.0

/** Trails as places with steps between them. Trails that share a place are connected there. */
internal class TrailNetwork(trails: List<List<Corner>>) {
    private val indices = HashMap<Corner, Int>()
    private val steps = mutableListOf<MutableList<Int>>()
    val places: List<Corner> field = mutableListOf<Corner>()

    init {
        for (trail in trails) for ((start, end) in trail.zipWithNext()) {
            val count = ceil(start.distanceTo(end) / STEP).toInt()
            for (step in 1..count) connect(start.towards(end, step - 1, count), start.towards(end, step, count))
        }
    }

    fun neighbours(place: Int): List<Int> = steps[place]

    private fun connect(start: Corner, end: Corner) {
        val from = indexOf(start)
        val to = indexOf(end)
        steps[from] += to
        steps[to] += from
    }

    private fun indexOf(place: Corner): Int = indices.getOrPut(place) {
        places += place
        steps += mutableListOf<Int>()
        places.lastIndex
    }
}

/** The ends stay exactly as they are, because that is how trails are recognized as connected. */
private fun Corner.towards(end: Corner, step: Int, count: Int): Corner = when (step) {
    0 -> this
    count -> end
    else -> this + (end - this) * (step.toDouble() / count)
}
