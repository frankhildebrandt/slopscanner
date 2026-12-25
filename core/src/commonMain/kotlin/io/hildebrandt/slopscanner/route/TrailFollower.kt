package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner

/** How much dearer a step on the drawn line is than one on a trail, so that it is only taken where no trail is known. */
private const val OFF_TRAIL_PRICE = 6.0

/** What it costs to leave or enter a trail, in tolerances. Otherwise the way would cut the corners of a trail. */
private const val CHANGE_PRICE = 4.0

/** The distance between two places on the drawn line, in meters on the ground. */
private const val LINE_STEP = 10.0

/** How far a trail may be away from the drawn line, and how far it can be reached from there, in tolerances. */
private const val MAX_DISTANCE = 6.0
private const val MAX_ENTRANCE = 2.0

/** The way from a trail to the middle of a drawn station is not walked if it is not longer than this, in tolerances. */
private const val MAX_END = 3.0

/** A place on the route, which is on a trail or only on the drawn line. */
internal class RoutePlace(val place: Corner, val isOnTrail: Boolean)

/**
 * Walks along the trails of the [network], as close to a drawn line as possible. A line that is off by the [tolerance],
 * in meters on the ground, is about as good as one that is twice as long.
 */
internal class TrailFollower(private val network: TrailNetwork, private val tolerance: Double, private val groundScale: Double) {
    private val trails = network.places
    private val index = PlaceIndex(trails, MAX_DISTANCE * tolerance / groundScale)

    /** Follows all [legs] of the line, one after the other. */
    fun follow(legs: List<List<Corner>>): List<RoutePlace> {
        var last: Int? = null
        return legs.flatMap { leg ->
            val way = walk(leg, last)
            last = way.lastOrNull()?.takeIf { it < trails.size }
            val line = leg.onLine()
            way.map { RoutePlace(trails.getOrElse(it) { index -> line[index - trails.size] }, isOnTrail = it < trails.size) }
        }
    }

    private fun List<Corner>.onLine() = evenly(LINE_STEP / groundScale)

    /** The places of the network come first, and then the ones on the drawn line. */
    private fun walk(leg: List<Corner>, start: Int?): List<Int> {
        val line = leg.onLine()
        val distances = DoubleArray(trails.size) { Double.POSITIVE_INFINITY }
        val entrances = List(line.size) { mutableListOf<Int>() }
        val exits = HashMap<Int, MutableList<Int>>()
        line.forEachIndexed { step, place ->
            index.forEachNear(place) { trail, distance ->
                distances[trail] = minOf(distances[trail], distance * groundScale)
                if (distance * groundScale < MAX_ENTRANCE * tolerance) {
                    entrances[step] += trail
                    exits.getOrPut(trail) { mutableListOf() } += step
                }
            }
        }

        fun price(from: Corner, to: Corner) = from.distanceTo(to) * groundScale * OFF_TRAIL_PRICE
        fun Int.detour() = (distances[this] / tolerance).let { it * it }

        val way = cheapestWay(trails.size + line.size, start ?: trails.size, trails.size + line.lastIndex) { node, visit ->
            if (node < trails.size) {
                for (next in network.neighbours(node)) {
                    val length = trails[node].distanceTo(trails[next]) * groundScale
                    if (distances[next].isFinite()) visit(next, (length * (1 + node.detour() + next.detour())).toFloat())
                }
                for (step in exits[node].orEmpty()) visit(trails.size + step, (price(trails[node], line[step]) + CHANGE_PRICE * tolerance).toFloat())
            } else {
                val step = node - trails.size
                for (next in listOf(step - 1, step + 1)) {
                    if (next in line.indices) visit(trails.size + next, price(line[step], line[next]).toFloat())
                }
                for (trail in entrances[step]) visit(trail, (price(line[step], trails[trail]) + CHANGE_PRICE * tolerance).toFloat())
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
