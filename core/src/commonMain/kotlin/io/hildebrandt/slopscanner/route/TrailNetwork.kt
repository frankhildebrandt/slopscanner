package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.ceil

/** The largest step on a trail, in meters on the flat map. */
private const val STEP = 20.0

/** Restrictions and difficulty belong to an edge. A junction can lead onto several very different trails. */
internal class TrailStep(val to: Int, val info: TrailInfo)

/** Trails are connected at shared nodes. The same coordinates on and under a bridge are not a junction. */
internal class TrailNetwork(trails: List<Trail<Corner>>) {
    private val notices = HashMap<Int, TrailInfo>()
    private val steps = mutableListOf<MutableList<TrailStep>>()
    val places: List<Corner> field = mutableListOf<Corner>()

    init {
        val nodes = HashMap<Long, Int>()
        val unnamed = HashMap<Corner, Int>()
        fun indexOf(trail: Trail<Corner>, index: Int): Int {
            val place = trail.points[index]
            val node = trail.nodes.getOrNull(index) ?: return unnamed.getOrPut(place) { addPlace(place) }
            val vertex = nodes.getOrPut(node) { addPlace(place) }
            val notice = trail.notices[node] ?: return vertex
            notices[vertex] = notices[vertex]?.combinedWith(notice) ?: notice
            return vertex
        }

        // First merge ways with the same original nodes, including ways recorded in reverse. Subdividing
        // each way separately would make a second, apparently unrestricted path along the very same edge.
        for (trail in trails) for (index in 1..trail.points.lastIndex) {
            if (trail.points[index - 1] == trail.points[index]) continue
            val from = indexOf(trail, index - 1)
            val to = indexOf(trail, index)
            if (from == to) continue
            addStep(from, to, trail.info)
            addStep(to, from, trail.reverse ?: trail.info)
        }
        val originalCount = places.size
        for (from in 0 until originalCount) for (index in steps[from].indices) {
            val to = steps[from][index].to
            if (from < to && to < originalCount) subdivide(from, to, index)
        }
    }

    fun neighbours(place: Int): List<TrailStep> = steps[place]

    /** A gate belongs to the node itself, never to a crossing at the same coordinates. */
    fun noticeAt(index: Int): TrailInfo? = notices[index]

    private fun addStep(from: Int, to: Int, info: TrailInfo) {
        val neighbours = steps[from]
        val existing = neighbours.indexOfFirst { it.to == to }
        if (existing < 0) neighbours += TrailStep(to, info)
        else neighbours[existing] = TrailStep(to, neighbours[existing].info.combinedWith(info))
    }

    /** Insert intermediate points in both directions. Each new point belongs exclusively to this edge. */
    private fun subdivide(from: Int, to: Int, index: Int) {
        val start = places[from]
        val end = places[to]
        val count = ceil(start.distanceTo(end) / STEP).toInt()
        if (count <= 1) return
        val reverse = steps[to].indexOfFirst { it.to == from }
        val forward = steps[from][index]
        val backward = steps[to][reverse].info
        var previous = from
        for (step in 1 until count) {
            val next = addPlace(start + (end - start) * (step.toDouble() / count))
            if (previous == from) steps[from][index] = TrailStep(next, forward.info)
            else steps[previous] += TrailStep(next, forward.info)
            steps[next] += TrailStep(previous, backward)
            previous = next
        }
        steps[previous] += forward
        steps[to][reverse] = TrailStep(previous, backward)
    }

    private fun addPlace(place: Corner): Int {
        places += place
        steps += mutableListOf<TrailStep>()
        return places.lastIndex
    }
}

internal fun strongestAccess(first: TrailAccess?, second: TrailAccess?): TrailAccess? = when {
    first == TrailAccess.CLOSED || second == TrailAccess.CLOSED -> TrailAccess.CLOSED
    first == TrailAccess.RESTRICTED || second == TrailAccess.RESTRICTED -> TrailAccess.RESTRICTED
    else -> first ?: second
}

/** Missing information on a second way must not suppress a restriction, condition or grade. */
private fun TrailInfo.combinedWith(other: TrailInfo): TrailInfo {
    if (this == other) return this
    val rules = when {
        condition == null -> other.condition
        other.condition == null || condition == other.condition -> condition
        else -> boundedCondition((condition.split(" · ") + other.condition.split(" · ")).distinct().sorted().joinToString(" · "))
    }
    return TrailInfo(
        listOfNotNull(difficulty, other.difficulty).maxOrNull(),
        viaFerrata || other.viaFerrata,
        strongestAccess(access, other.access),
        rules,
    )
}
