package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.page.median
import io.hildebrandt.slopscanner.page.parallelMap
import io.hildebrandt.slopscanner.recognition.Corner

/** How far the names alone may put a route next to its real place, in pixels. */
private const val MAX_OFFSET = 90.0

/** A route at this distance is as bad as one that fits the line so many pixels worse. It decides between trails with the same shape. */
private const val OFFSET_PRICE = 2.0

/** The trails are needed a little further than that. */
private const val MARGIN = 120.0

/** No point of the line counts as further away from a trail than this, in pixels. */
private const val DISTANCE_LIMIT = 12.0

/** How far a trail may usually be from the drawn line, in pixels, and at least in meters. */
private const val TOLERANCE = 4.0
private const val MIN_TOLERANCE = 25.0

/** Trails count as close to the line up to this distance, in tolerances. */
private const val NEAR = 12.0

private const val ROUNDS = 5
private const val PASSES = 5

/** The distance between the points that are compared, in pixels on the line and in meters on the route. */
private const val LINE_STEP = 3.0
private const val ROUTE_STEP = 5.0

/** The part of the earth in which the trails have to be known to find a [line] again. */
internal fun areaAround(line: List<Corner>, position: Similarity): Area {
    val places = line.map(position::toMap)
    val margin = MARGIN * position.scale
    val first = Corner(places.minOf { it.x }, places.minOf { it.y })
    val last = Corner(places.maxOf { it.x }, places.maxOf { it.y })
    // A valid trace near the date line can have a search margin on the other side. Only clip the margin.
    if (!first.toGeo().isValid || !last.toGeo().isValid) throw RouteException(RouteFailure.TOO_LARGE)
    val southWest = Corner(first.x - margin, first.y - margin).toGeo()
    val northEast = Corner(last.x + margin, last.y + margin).toGeo()
    return Area(
        maxOf(-MAX_LATITUDE, southWest.latitude), maxOf(-180.0, southWest.longitude),
        minOf(MAX_LATITUDE, northEast.latitude), minOf(180.0, northEast.longitude),
    )
}

/** Lays a drawn line onto the real [trails], starting at about the right [position]. Null if there is no trail near it, or if the line has no length. */
internal fun matchTrails(drawn: TracedLine, position: Similarity, trails: List<Trail<GeoPoint>>): FoundRoute? {
    val line = drawn.points
    if (line.length() == 0.0) return null
    val ways = trails.projected()
    if (ways.isEmpty()) return null
    val groundScale = position.toMap(line.first()).groundScale
    val pixel = position.scale * groundScale
    val slider = LineSlider(line, TrailMap(ways.map { it.points }), MAX_OFFSET * pixel, DISTANCE_LIMIT * pixel)
    val middle = line[line.size / 2]
    val routes = slider.slide(position).parallelMap { start ->
        followTrails(drawn, start, ways, fixed = false)?.let { it to offsetPrice(middle, position, start) }
    }
    return routes.filterNotNull().minByOrNull { (route, price) -> route.misfit + price }?.first
}

/** Manual landmarks fix the projection. A close parallel path must not pull the whole photograph out of position. */
internal fun matchCalibrated(drawn: TracedLine, position: Similarity, trails: List<Trail<GeoPoint>>): FoundRoute? {
    if (drawn.points.length() == 0.0 || !position.scale.isFinite() || position.scale == 0.0) return null
    val ways = trails.projected()
    if (ways.isEmpty()) return null
    return followTrails(drawn, position, ways, fixed = true)
}

private fun List<Trail<GeoPoint>>.projected() =
    filter { it.points.size > 1 }.map { trail ->
        Trail(trail.points.map { it.toMap() }, trail.nodes, trail.info, trail.reverse, trail.notices)
    }

private fun offsetPrice(middle: Corner, position: Similarity, start: Similarity): Double {
    val offset = position.toMap(middle).distanceTo(start.toMap(middle)) / (MAX_OFFSET * position.scale)
    return OFFSET_PRICE * offset * offset
}

/** Finds the way closest to the line. Only a position inferred from printed names needs further fitting. */
private fun followTrails(drawn: TracedLine, position: Similarity, ways: List<Trail<Corner>>, fixed: Boolean): FoundRoute? {
    val line = drawn.points
    val pixels = line.evenly(LINE_STEP)
    val groundScale = position.toMap(line.first()).groundScale
    val tolerance = maxOf(TOLERANCE * position.scale * groundScale, MIN_TOLERANCE)
    val network = TrailNetwork(ways.near(line.map(position::toMap), NEAR * tolerance / groundScale))
    val follower = TrailFollower(network, tolerance, groundScale)
    var fitted = position
    val rounds = if (fixed) 1 else ROUNDS
    for (round in 1..rounds) {
        val route = follower.follow(drawn.legs.map { leg -> leg.map(fitted::toMap) })
        if (route.none { it.incoming != null && !it.isPointNotice }) return null
        val places = PlaceIndex(route.map { it.place }.evenly(ROUTE_STEP / groundScale), tolerance / groundScale)
        if (!fixed) fitted = tie(pixels, places, fitted) ?: return null
        if (round == rounds) {
            val offsets = pixels.map(fitted::toMap).map { place -> places.nearest(place).distanceTo(place) }
            return FoundRoute(route.toParts(fitted), offsets.median() / fitted.scale)
        }
    }
    return null
}

/** The trails that come close to the [line] at any of their places. */
private fun List<Trail<Corner>>.near(line: List<Corner>, reach: Double): List<Trail<Corner>> {
    val index = PlaceIndex(line.evenly(reach / 2), reach)
    return filter { trail -> trail.points.evenly(reach / 2).any(index::hasPlaceNear) }
}

/** Fits the position once more, so that the drawn line lies on the [route] that was found. */
private fun tie(pixels: List<Corner>, route: PlaceIndex, position: Similarity): Similarity? {
    return (1..PASSES).fold(position) { current, _ ->
        val pairs = pixels.map { pixel -> current.toMap(pixel).let { place -> Anchor(pixel, route.nearest(place)) to place } }
        val distances = pairs.map { (anchor, place) -> anchor.place.distanceTo(place) }
        val usual = distances.median() + 1
        val fit = fitSimilarity(pairs.mapIndexed { index, (anchor) -> Anchor(anchor.pixel, anchor.place, weight = 1 / maxOf(distances[index], usual)) })
        // A very short round trip can leave just the same point twice.
        if (fit.scale == 0.0 || !fit.scale.isFinite()) return null
        fit
    }
}
