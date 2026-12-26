package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.hypot

/** How much dearer a step on the drawn line is than one on a trail, so that it is only taken where no trail is known. */
private const val OFF_TRAIL_PRICE = 6.0

/** Discourage cutting corners or following part of an unrelated crossing. */
private const val CHANGE_PRICE = 4.0

/** The distance between two places on the drawn line, in meters on the ground. */
private const val LINE_STEP = 10.0

/** How far a trail may be away from the drawn line, and how far it can be reached from there, in tolerances. */
private const val MAX_DISTANCE = 6.0
private const val MAX_ENTRANCE = 2.0

/** The way from a trail to the middle of a drawn station is not walked if it is not longer than this, in tolerances. */
private const val MAX_END = 3.0

/** [incoming] describes the edge just walked, or is null at the start and on stretches only known from the drawing. */
internal class RoutePlace(val place: Corner, val incoming: TrailInfo?, val isPointNotice: Boolean = false)

/**
 * Walks along the trails of the [network], as close to a drawn line as possible. A line that is off by the [tolerance],
 * in meters on the ground, is about as good as one that is twice as long.
 */
internal class TrailFollower(private val network: TrailNetwork, private val tolerance: Double, private val groundScale: Double) {
    private val trails = network.places
    private val index = PlaceIndex(trails, MAX_DISTANCE * tolerance / groundScale)

    /** Follows all [legs] of the line, one after the other. */
    fun follow(legs: List<List<Corner>>): List<RoutePlace> = buildList {
        var last: Int? = null
        for (leg in legs) {
            val line = leg.evenly(LINE_STEP / groundScale)
            val way = walk(line, last)
            for ((step, node) in way.withIndex()) {
                val place = trails.getOrElse(node) { line[it - trails.size] }
                // The next leg starts where the previous one ended. Never insert an unknown edge just for a tap.
                if (step == 0 && lastOrNull()?.place == place) continue
                val from = way.getOrNull(step - 1)
                val info = if (from != null && from < trails.size && node < trails.size) {
                    network.neighbours(from).first { it.to == node }.info
                } else null
                add(RoutePlace(place, info))
                // A gate applies at its node. Keep a zero-length part there rather than closing an adjacent way.
                if (node < trails.size) network.noticeAt(node)?.let { add(RoutePlace(place, it, isPointNotice = true)) }
            }
            last = way.lastOrNull()?.takeIf { it < trails.size }
        }
    }

    /** The places of the network come first, and then the ones on the drawn line. */
    private fun walk(line: List<Corner>, start: Int?): List<Int> {
        val distances = DoubleArray(trails.size) { Double.POSITIVE_INFINITY }
        val entrances = List(line.size) { mutableListOf<Int>() }
        val exits = HashMap<Int, MutableList<Int>>()
        line.forEachIndexed { step, place ->
            val previous = line[maxOf(0, step - 1)]
            val dx = place.x - previous.x
            val dy = place.y - previous.y
            val squared = dx * dx + dy * dy
            index.forEachNear(place) { trail, distance ->
                // Distance to the segment, not to the 10 m samples. Otherwise an offset parallel
                // trail whose nodes happen to line up with the samples could win on a straight path.
                val x = trails[trail].x - previous.x
                val y = trails[trail].y - previous.y
                val fraction = if (squared == 0.0) 0.0 else ((x * dx + y * dy) / squared).coerceIn(0.0, 1.0)
                val detour = hypot(x - dx * fraction, y - dy * fraction)
                distances[trail] = minOf(distances[trail], detour * groundScale)
                // The last leg may have ended up to MAX_END away. Always let it return to the line.
                if (distance * groundScale < MAX_ENTRANCE * tolerance || step == 0 && trail == start) {
                    entrances[step] += trail
                    exits.getOrPut(trail) { mutableListOf() } += step
                }
            }
        }

        fun price(from: Corner, to: Corner) = from.distanceTo(to) * groundScale * OFF_TRAIL_PRICE
        fun change(trail: Int, step: Int): Float {
            val distance = trails[trail].distanceTo(line[step]) * groundScale
            // Near a tap or the end of a mapped path the full change cost could erase a short, exact
            // match. In the middle of both lines keep it, or a crossing might split a real gap.
            val atEnd = step == 0 || step == line.lastIndex || network.neighbours(trail).size == 1
            val change = if (atEnd) minOf(tolerance, distance) else tolerance
            return (distance * OFF_TRAIL_PRICE + CHANGE_PRICE * change).toFloat()
        }
        fun Int.detour() = (distances[this] / tolerance).let { it * it }

        val way = cheapestWay(trails.size + line.size, start ?: trails.size, trails.size + line.lastIndex) { node, visit ->
            if (node < trails.size) {
                for (edge in network.neighbours(node)) {
                    val next = edge.to
                    if (!distances[next].isFinite()) continue
                    val length = trails[node].distanceTo(trails[next]) * groundScale
                    // Reconstruct the printed route even when it is closed. An open diversion may be a different trail.
                    visit(next, (length * (1 + node.detour() + next.detour())).toFloat())
                }
                for (step in exits[node].orEmpty()) visit(trails.size + step, change(node, step))
            } else {
                val step = node - trails.size
                for (next in listOf(step - 1, step + 1)) {
                    if (next in line.indices) visit(trails.size + next, price(line[step], line[next]).toFloat())
                }
                for (trail in entrances[step]) visit(trail, change(trail, step))
            }
        }
        return way.withoutLooseEnds(line)
    }

    /** If the leg uses any trail, it starts and ends there, unless that is too far away from the ends of the [line]. */
    private fun List<Int>.withoutLooseEnds(line: List<Corner>): List<Int> {
        val first = indexOfFirst { it < trails.size }
        val last = indexOfLast { it < trails.size }
        if (first < 0) return this
        val isStartNear = trails[this[first]].distanceTo(line.first()) * groundScale < MAX_END * tolerance
        val isEndNear = trails[this[last]].distanceTo(line.last()) * groundScale < MAX_END * tolerance
        return subList(if (isStartNear) first else 0, if (isEndNear) last + 1 else size)
    }
}
