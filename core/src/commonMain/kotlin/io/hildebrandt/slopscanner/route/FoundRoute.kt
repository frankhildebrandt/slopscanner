package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner

/** At least this share of the route has to be on trails, and the drawn line may not be further away from it, in pixels. */
private const val MIN_TRAIL_SHARE = 0.9
private const val MAX_OFFSET = 1.5

/** A route that is only drawn is as bad as one that is this many pixels off. */
private const val GAP_WEIGHT = 10.0

/** A stretch with the same trail information. [isOnTrail] excludes both unknown and explicitly blocked stretches. */
data class RoutePart(val points: List<GeoPoint>, val line: List<Corner>, val isOnTrail: Boolean, val info: TrailInfo = TrailInfo()) {
    val meters: Double = points.map { it.toMap() }.groundLength()
}

/** Use the local scale along the way, so that walking it backwards gives the same length. */
internal fun List<Corner>.groundLength(): Double = zipWithNext { a, b -> a.distanceTo(b) * (a.groundScale + b.groundScale) / 2 }.sum()

/**
 * A route on earth. The [offset] is how far the drawn line usually is from it, in pixels. That does not show whether
 * the line was traced correctly or whether another trail runs next to the right one. [checkedOn] is the ISO date
 * the trail data was retrieved. Older route files have no such date or information about access.
 */
data class FoundRoute(val parts: List<RoutePart>, val offset: Double, val checkedOn: String? = null) {
    val meters: Double = parts.sumOf { it.meters }
    val report: TrailReport by lazy { TrailReport(parts) }

    /** A closed path has known geometry and its own warning. A gap has neither. */
    val gaps: List<RoutePart> = parts.filter { !it.isOnTrail && !it.info.blocked }

    val trailShare: Double = if (meters > 0) parts.sumOf { if (it.isOnTrail && !it.info.blocked) it.meters else 0.0 } / meters else 0.0

    /** A closed trail is still a match for the drawing. Penalizing it as a gap could hide the closure on a parallel path. */
    private val gapShare: Double = if (meters > 0) gaps.sumOf { it.meters } / meters else 1.0
    internal val misfit: Double get() = offset + GAP_WEIGHT * gapShare

    /** A gap between different levels of a crossing can start and end at the same place and have no length. */
    val geometryMatches: Boolean = 1 - gapShare >= MIN_TRAIL_SHARE && offset <= MAX_OFFSET &&
        gaps.none { it.points.firstOrNull() == it.points.lastOrNull() }
    val fitsTrails: Boolean = geometryMatches && parts.none { it.info.access != null }
}

/** Cut exactly at changes of trail, difficulty or access. Neighbouring parts share the place between them. */
internal fun List<RoutePlace>.toParts(position: Similarity): List<RoutePart> {
    if (size < 2) return emptyList()
    val cuts = listOf(0) + (1 until lastIndex).filter { this[it].incoming != this[it + 1].incoming } + lastIndex
    return cuts.zipWithNext { start, end ->
        val places = subList(start, end + 1).map { it.place }
        val info = this[start + 1].incoming
        RoutePart(places.map { it.toGeo() }, places.map(position::toPhoto), info != null && !info.blocked, info ?: TrailInfo())
    }
}
