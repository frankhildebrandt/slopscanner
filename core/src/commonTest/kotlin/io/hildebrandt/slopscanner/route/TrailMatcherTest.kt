package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrailMatcherTest {
    private val origin = GeoPoint(47.0, 8.0).toMap()

    /** Twelve meters per pixel. */
    private val truth = Similarity(12 / origin.groundScale, 0.0, origin)

    /** Where the names alone put the map: 30 pixels away and a bit too large. */
    private val guess = Similarity(truth.real * 1.02, truth.imaginary, truth.shift + Corner(300 / origin.groundScale, -200 / origin.groundScale))

    private val route = List(120) { Corner(50.0 + 5 * it, 300 + 60 * sin(it / 9.0) + 25 * sin(it / 3.7)) }
    private val drawn = route.mapIndexed { index, place -> place + Corner(sin(index * 1.3), sin(index * 2.1)) }

    @Test
    fun `a line with a rough position ends up exactly on its trail`() {
        val found = assertNotNull(matchTrails(TracedLine(listOf(drawn)), guess, listOf(route.onEarth(), crossing(), parallel())))
        assertTrue(found.fitsTrails)
        assertEquals(listOf(true), found.parts.map { it.isOnTrail })
        assertTrue(found.offTheRoute() < 3, "It is off by ${found.offTheRoute()} meters")
        assertEquals(route.map(truth::toMap).length() * origin.groundScale, found.meters, absoluteTolerance = 150.0)
        assertTrue(found.parts.single().line.distanceTo(route) < 5)
    }

    @Test
    fun `where no trail is known the drawn line is taken and marked`() {
        val trails = listOf(route.take(50).onEarth(), route.drop(80).onEarth(), crossing())
        val found = assertNotNull(matchTrails(TracedLine(listOf(drawn.take(65), drawn.drop(64))), guess, trails))
        assertEquals(listOf(true, false, true), found.parts.map { it.isOnTrail })
        assertEquals(0.75, found.trailShare, absoluteTolerance = 0.06)
        assertFalse(found.fitsTrails)
        assertTrue(found.offTheRoute() < 60, "It is off by ${found.offTheRoute()} meters")
        for ((before, after) in found.parts.zipWithNext()) assertEquals(before.points.last(), after.points.first())
    }

    @Test
    fun `a bend that the map leaves out is still walked`() {
        val start = route[60]
        val end = route[68]
        val bend = listOf(start, start + Corner(0.0, 11.0), end + Corner(0.0, 11.0), end)
        val trail = route.take(60) + bend + route.drop(69)
        val shortened = drawn.take(60) + start + end + drawn.drop(69)
        val found = assertNotNull(matchTrails(TracedLine(listOf(shortened)), guess, listOf(trail.onEarth())))
        assertEquals(listOf(true), found.parts.map { it.isOnTrail })
        assertEquals(trail.map(truth::toMap).length() * origin.groundScale, found.meters, absoluteTolerance = 150.0)
    }

    @Test
    fun `there and back again is walked twice`() {
        val found = assertNotNull(matchTrails(TracedLine(listOf(drawn, drawn.asReversed())), guess, listOf(route.onEarth())))
        assertEquals(2 * route.map(truth::toMap).length() * origin.groundScale, found.meters, absoluteTolerance = 300.0)
    }

    @Test
    fun `trails with another shape do not pass for the route`() {
        val grid = List(8) { way(0, 90 * it, 700, 90 * it).onEarth() }
        val found = matchTrails(TracedLine(listOf(drawn)), guess, grid)
        assertTrue(found == null || !found.fitsTrails)
    }

    @Test
    fun `without any trail nearby there is no route`() {
        assertNull(matchTrails(TracedLine(listOf(drawn)), guess, emptyList()))
        assertNull(matchTrails(TracedLine(listOf(drawn)), guess, listOf(way(5000, 5000, 5100, 5000).onEarth())))
    }

    @Test
    fun `a line without any length is no route and a very short one does no harm`() {
        val point = List(3) { route[60] }
        assertNull(matchTrails(TracedLine(listOf(point, point)), guess, listOf(route.onEarth())))
        matchTrails(TracedLine(listOf(point, listOf(route[60], route[60] + Corner(1.0, 1.0)))), guess, listOf(route.onEarth()))
    }

    @Test
    fun `the area has room for a wrong guess`() {
        val area = areaAround(drawn, guess)
        val places = route.onEarth()
        assertTrue(places.all { it.latitude in area.south..area.north && it.longitude in area.west..area.east })
    }

    private fun FoundRoute.offTheRoute(): Double =
        parts.flatMap { it.points }.map { it.toMap() }.distanceTo(route.map(truth::toMap)) * origin.groundScale

    private fun List<Corner>.onEarth() = map { truth.toMap(it).toGeo() }

    private fun crossing() = way(300, 100, 320, 500).onEarth()

    /** Has the same shape as the route, but is further away from the guess. */
    private fun parallel() = route.map { it + Corner(0.0, 60.0) }.onEarth()
}
