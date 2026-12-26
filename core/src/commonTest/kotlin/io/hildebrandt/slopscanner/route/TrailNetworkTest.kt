package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrailNetworkTest {
    private val position = Similarity(1.0, 0.0, Corner(0.0, 0.0))

    @Test
    fun `difficulty and closure follow exactly the same edges in both directions across taps`() {
        val alpine = TrailInfo(difficulty = TrailDifficulty.ALPINE_HIKING, viaFerrata = true)
        val closed = TrailInfo(access = TrailAccess.CLOSED)
        val network = TrailNetwork(listOf(
            Trail(way(0, 0, 200, 0), info = alpine),
            Trail(way(200, 0, 400, 0), info = alpine.copy()),
            Trail(way(400, 0, 420, 0), info = closed),
            Trail(way(420, 0, 1000, 0)),
        ))
        val follower = TrailFollower(network, 25.0, 1.0)
        val legs = listOf(way(0, 0, 200, 0), way(200, 0, 400, 0), way(400, 0, 1000, 0))
        val found = FoundRoute(follower.follow(legs).toParts(position), 0.0)
        assertEquals(listOf(alpine, closed, TrailInfo()), found.parts.map { it.info })
        assertEquals(listOf(true, false, true), found.parts.map { it.isOnTrail })
        assertEquals(400.0, found.parts.first().meters, absoluteTolerance = 0.001)
        assertEquals(20.0, found.parts[1].meters, absoluteTolerance = 0.001)
        assertEquals(0.98, found.trailShare, absoluteTolerance = 0.001)
        assertTrue(found.gaps.isEmpty())
        assertFalse(found.fitsTrails)
        assertEquals(0.0, found.misfit)
        val backwards = follower.follow(legs.asReversed().map { it.asReversed() }).toParts(position)
        assertEquals(found.parts.asReversed().map { it.info }, backwards.map { it.info })
        assertEquals(found.parts.asReversed().map { it.points.asReversed() }, backwards.map { it.points })
    }

    @Test
    fun `sharing a junction with a restricted trail does not mark the path across it`() {
        val crossing = Trail(way(500, -400, 500, 0, 500, 400), info = TrailInfo(viaFerrata = true, access = TrailAccess.RESTRICTED))
        val across = Trail(way(0, 0, 500, 0, 1000, 0))
        val network = TrailNetwork(listOf(crossing, across))
        val route = TrailFollower(network, 25.0, 1.0).follow(listOf(way(0, 0, 500, 0), way(500, 0, 1000, 0)))
        val found = FoundRoute(route.toParts(position), 0.0)
        assertEquals(TrailInfo(), found.parts.single().info)
        assertTrue(found.fitsTrails)
    }

    @Test
    fun `conditional access is a warning with the original condition even on a continuous path`() {
        val info = TrailInfo(access = TrailAccess.CONDITIONAL, condition = "no @ (Nov-Apr)")
        val path = way(0, 0, 300, 0)
        val network = TrailNetwork(listOf(Trail(path, info = info)))
        val found = FoundRoute(TrailFollower(network, 25.0, 1.0).follow(listOf(path)).toParts(position), 0.0)
        assertEquals(info, found.parts.single().info)
        assertTrue(found.parts.single().isOnTrail)
        assertTrue(found.gaps.isEmpty())
        assertFalse(found.fitsTrails)
    }

    @Test
    fun `only points on both original trails form a junction`() {
        val across = way(-40, 0, 40, 0)
        val along = way(0, -40, 0, 40)
        val junction = Corner(0.0, 0.0)
        assertFalse(connected(Trail(across), Trail(along)))
        assertFalse(connected(Trail(across), Trail(listOf(junction, along.last()))))
        assertTrue(connected(Trail(listOf(across.first(), junction)), Trail(listOf(junction, along.last()))))
    }

    @Test
    fun `only the same node joins two ways at the same coordinates`() {
        val across = Trail(way(-300, 0, 0, 0, 300, 0), listOf(1L, 5_000_000_000L, 2L))
        val along = Trail(way(0, -300, 0, 0, 0, 300), listOf(3L, 9_294_967_296L, 4L))
        assertFalse(connected(across, along))
        assertTrue(connected(across, along.copy(nodes = listOf(3L, 5_000_000_000L, 4L))))

        val network = TrailNetwork(listOf(across, along))
        val route = TrailFollower(network, 25.0, 1.0).follow(listOf(way(-300, 0, 0, 0), way(0, 0, 0, 300)))
        val found = FoundRoute(route.toParts(Similarity(1.0, 0.0, Corner(0.0, 0.0))), 0.0)
        assertEquals(0.0, found.gaps.single().meters)
        assertFalse(found.fitsTrails)
        assertContains(found.toGpx(GpxTexts("Tour", "Careful", "Gap", testTrailLabels)), "<name>Gap 1</name>")
    }

    @Test
    fun `the nearest place agrees with a full search even on ties and outside the index`() {
        val places = way(1, 0, -1, 0, 10, 10, 0, 5)
        val index = PlaceIndex(places, 2.0)
        for (point in way(0, 0, 1, 0, 0, 3, 5, 5, 100, -100)) {
            assertEquals(places.minBy(point::distanceTo), index.nearest(point))
        }
    }

    @Test
    fun `length follows the local scale in either direction`() {
        val points = listOf(GeoPoint(60.0, 8.0), GeoPoint(60.1, 8.0))
        val north = RoutePart(points, emptyList(), true)
        val south = RoutePart(points.reversed(), emptyList(), true)
        assertEquals(11_131.95, north.meters, absoluteTolerance = 0.1)
        assertEquals(north.meters, south.meters)
    }

    private fun connected(first: Trail<Corner>, second: Trail<Corner>): Boolean {
        val network = TrailNetwork(listOf(first, second))
        val start = network.places.indexOf(first.points.first())
        val goal = network.places.indexOf(second.points.last())
        return cheapestWay(network.places.size, start, goal) { node, visit ->
            for (step in network.neighbours(node)) visit(step.to, 1f)
        }.isNotEmpty()
    }
}
