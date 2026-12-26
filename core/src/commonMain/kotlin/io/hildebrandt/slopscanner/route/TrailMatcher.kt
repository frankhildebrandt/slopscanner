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
    val southWest = Corner(places.minOf { it.x } - margin, places.minOf { it.y } - margin).toGeo()
    val northEast = Corner(places.maxOf { it.x } + margin, places.maxOf { it.y } + margin).toGeo()
    return Area(southWest.latitude, southWest.longitude, northEast.latitude, northEast.longitude)
}

/** Lays a drawn line onto the real [trails], starting at about the right [position]. Null if there is no trail near it, or if the line has no length. */
internal fun matchTrails(drawn: TracedLine, position: Similarity, trails: List<List<GeoPoint>>): FoundRoute? {
    val ways = trails.map { trail -> trail.map { it.toMap() } }.filter { it.size > 1 }
    if (ways.isEmpty() || drawn.points.length() == 0.0) return null
    val groundScale = position.toMap(drawn.points.first()).groundScale
    val pixel = position.scale * groundScale
    val slider = LineSlider(drawn.points, TrailMap(ways), MAX_OFFSET * pixel, DISTANCE_LIMIT * pixel)
    val routes = slider.slide(position).parallelMap { start -> followTrails(drawn, start, ways)?.let { it to offsetPrice(drawn, position, start) } }
    return routes.filterNotNull().minByOrNull { (route, price) -> route.misfit + price }?.first
}

private fun offsetPrice(drawn: TracedLine, position: Similarity, start: Similarity): Double {
    val middle = drawn.points[drawn.points.size / 2]
    val offset = position.toMap(middle).distanceTo(start.toMap(middle)) / (MAX_OFFSET * position.scale)
    return OFFSET_PRICE * offset * offset
}

/** Finds the way along the trails that is closest to the line at this [position], and corrects the position with it. */
private fun followTrails(drawn: TracedLine, position: Similarity, ways: List<List<Corner>>): FoundRoute? {
    val groundScale = position.toMap(drawn.points.first()).groundScale
    val tolerance = maxOf(TOLERANCE * position.scale * groundScale, MIN_TOLERANCE)
    val network = TrailNetwork(ways.near(drawn.points.map(position::toMap), NEAR * tolerance / groundScale))
    val follower = TrailFollower(network, tolerance, groundScale)
    var fitted = position
    var route = emptyList<RoutePlace>()
    repeat(ROUNDS) {
        route = follower.follow(drawn.legs.map { leg -> leg.map(fitted::toMap) })
        fitted = tie(drawn.points, route.map { it.place }.evenly(ROUTE_STEP / groundScale), fitted)
    }
    if (route.none { it.isOnTrail }) return null
    val places = route.map { it.place }.evenly(ROUTE_STEP / groundScale)
    val offsets = drawn.points.evenly(LINE_STEP).map(fitted::toMap).map { place -> places.minOf { it.distanceTo(place) } }
    return FoundRoute(route.toParts(fitted), offsets.median() / fitted.scale)
}

/** The trails that come close to the [line] at any of their places. */
private fun List<List<Corner>>.near(line: List<Corner>, reach: Double): List<List<Corner>> {
    val index = PlaceIndex(line.evenly(reach / 2), reach)
    return filter { trail -> trail.evenly(reach / 2).any { place -> var isNear = false; index.forEachNear(place) { _, _ -> isNear = true }; isNear } }
}

/** Fits the position once more, so that the drawn line lies on the [route] that was found. */
private fun tie(line: List<Corner>, route: List<Corner>, position: Similarity): Similarity {
    val pixels = line.evenly(LINE_STEP)
    return (1..PASSES).fold(position) { current, _ ->
        val pairs = pixels.map { pixel -> current.toMap(pixel).let { place -> Anchor(pixel, route.minBy(place::distanceTo)) to place } }
        val distances = pairs.map { (anchor, place) -> anchor.place.distanceTo(place) }
        val usual = distances.median() + 1
        fitSimilarity(pairs.mapIndexed { index, (anchor) -> Anchor(anchor.pixel, anchor.place, weight = 1 / maxOf(distances[index], usual)) })
    }
}
