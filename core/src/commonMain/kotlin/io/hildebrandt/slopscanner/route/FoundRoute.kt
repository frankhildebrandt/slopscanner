package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner

/** At least this share of the route has to be on trails, and the drawn line may not be further away from it, in pixels. */
private const val MIN_TRAIL_SHARE = 0.9
private const val MAX_OFFSET = 1.5

/** A route that is only drawn is as bad as one that is this many pixels off. */
private const val GAP_WEIGHT = 10.0

/** A part of a route. Where no trail is known, it is only as the map shows it. The [line] is the same part on the photo. */
data class RoutePart(val points: List<GeoPoint>, val line: List<Corner>, val isOnTrail: Boolean) {
    val meters: Double get() = points.map { it.toMap() }.let { it.length() * it.first().groundScale }
}

/**
 * A route on earth. The [offset] is how far the drawn line usually is from it, in pixels. That does not show whether
 * the line was traced correctly or whether another trail runs next to the right one.
 */
data class FoundRoute(val parts: List<RoutePart>, val offset: Double) {
    val meters: Double = parts.sumOf { it.meters }

    /** The parts without a known trail. */
    val gaps: List<RoutePart> get() = parts.filterNot { it.isOnTrail }

    val trailShare: Double = 1 - gaps.sumOf { it.meters } / meters

    /** Grows with the distance between the line and the trails and with the gaps. */
    internal val misfit: Double get() = offset + GAP_WEIGHT * (1 - trailShare)

    /** Whether the line and the trails have the same shape almost everywhere. */
    val fitsTrails: Boolean get() = trailShare >= MIN_TRAIL_SHARE && offset <= MAX_OFFSET
}

/** Cuts a route where it enters or leaves the known trails. Neighbouring parts share the place between them. */
internal fun List<RoutePlace>.toParts(position: Similarity): List<RoutePart> {
    val isOnTrail = zipWithNext { a, b -> a.isOnTrail && b.isOnTrail }
    val cuts = listOf(0) + (1..isOnTrail.lastIndex).filter { isOnTrail[it] != isOnTrail[it - 1] } + lastIndex
    return cuts.zipWithNext { start, end ->
        val places = subList(start, end + 1).map { it.place }
        RoutePart(places.map { it.toGeo() }, places.map(position::toPhoto), isOnTrail[start])
    }
}
