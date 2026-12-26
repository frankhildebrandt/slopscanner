package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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
    fun `a gate stays at its node across taps and a one way restriction follows the direction of travel`() {
        val answer = """{"elements":[
          {"type":"way","nodes":[1,5000000000,3],"tags":{"highway":"path","foot:backward":"no"},
           "geometry":[{"lat":0.0,"lon":0.0},{"lat":0.0,"lon":0.004},{"lat":0.0,"lon":0.01}]},
          {"type":"node","id":5000000000,"tags":{"barrier":"gate","foot":"private"}}
        ]}"""
        val trails = parseTrails(answer)
        val points = trails.single().points
        val legs = points.map { it.toMap() }.zipWithNext { a, b -> listOf(a, b) }
        val position = Similarity(1.0, 0.0, Corner(0.0, 0.0))
        val forward = assertNotNull(matchCalibrated(TracedLine(legs), position, trails))
        val gate = forward.report.sections.single()
        assertTrue(gate.isPoint)
        assertEquals(445.28, gate.fromMeters, 0.1)
        assertEquals(TrailAccess.RESTRICTED, gate.info.access)
        assertFalse(forward.fitsTrails)
        assertTrue(forward.geometryMatches)
        assertTrue(forward.gaps.isEmpty())
        val gpx = forward.toGpx(GpxTexts("Walk", "Check", "Gap", testTrailLabels))
        assertContains(gpx, """<wpt lat="0.000000" lon="0.004000"><name>1 · Restricted</name><desc>445 m</desc>""")
        val backward = assertNotNull(matchCalibrated(TracedLine(legs.reversed().map { it.reversed() }), position, trails))
        val restrictions = backward.report.sections
        assertEquals(listOf(TrailAccess.CLOSED, TrailAccess.RESTRICTED, TrailAccess.CLOSED), restrictions.map { it.info.access })
        assertEquals(667.92, restrictions[1].fromMeters, 0.1)
        assertEquals(forward.meters, backward.meters, 0.01)
    }

    @Test
    fun `manual landmarks keep the map fixed and distinguish a restricted trail from its open neighbour`() {
        val turned = Similarity(0.0, 1.0, Corner(0.0, 0.0))
        fun path(y: Int, info: TrailInfo = TrailInfo()) = Trail(way(0, y, 1000, y).map { turned.toMap(it).toGeo() }, info = info)
        val restricted = TrailInfo(access = TrailAccess.RESTRICTED)
        val trails = listOf(path(3, restricted), path(18))
        fun trace(y: Int) = TracedLine(listOf(way(0, y, 1000, y)))
        val found = assertNotNull(matchCalibrated(trace(0), turned, trails))
        assertEquals(restricted, found.parts.single().info)
        assertTrue(found.parts.single().line.all { it.y in 2.99..3.01 })
        assertTrue(found.offset >= 2.99)
        assertFalse(found.parts.single().isOnTrail)
        assertEquals(0.0, found.trailShare)
        assertTrue(found.gaps.isEmpty())
        assertFalse(found.fitsTrails)

        val neighbour = assertNotNull(matchCalibrated(trace(18), turned, trails))
        assertEquals(TrailInfo(), neighbour.parts.single().info)
        assertTrue(neighbour.parts.single().line.all { it.y in 17.99..18.01 })
        assertNull(matchCalibrated(trace(800), turned, trails))
    }

    @Test
    fun `automatic positioning does not hide a closed trail by jumping to a distant parallel path`() {
        val closed = TrailInfo(access = TrailAccess.CLOSED)
        val trails = listOf(route.onEarth().copy(info = closed), parallel())
        val found = assertNotNull(matchTrails(TracedLine(listOf(drawn)), guess, trails))
        assertTrue(found.offTheRoute() < 3)
        assertEquals(closed, found.parts.single().info)
        assertFalse(found.fitsTrails)
    }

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
    fun `a tap beyond the end of a trail does not lose the next leg or hide the gap`() {
        val position = Similarity(1.0, 0.0, Corner(0.0, 0.0))
        val legs = listOf(way(0, 0, 360, 0), way(360, 0, 700, 0), way(700, 0, 1000, 0))
        val trails = listOf(way(0, 0, 300, 0), way(500, 0, 1000, 0)).map { trail -> Trail(trail.map { it.toGeo() }) }
        val found = assertNotNull(matchTrails(TracedLine(legs), position, trails))
        assertEquals(listOf(true, false, true), found.parts.map { it.isOnTrail })
        assertEquals(1000.0, found.meters, absoluteTolerance = 1.0)
        assertEquals(200.0, found.gaps.single().meters, absoluteTolerance = 1.0)
        assertFalse(found.fitsTrails)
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
        val step = way(50, 300, 51, 300)
        assertNull(matchTrails(TracedLine(listOf(step, step.reversed())), truth, listOf(route.onEarth())))
    }

    @Test
    fun `the area has room for a wrong guess`() {
        val area = areaAround(drawn, guess)
        val places = route.onEarth().points
        assertTrue(places.all { it.latitude in area.south..area.north && it.longitude in area.west..area.east })
    }

    @Test
    fun `only the margin may cross the date line or the edge of the projection`() {
        val start = GeoPoint(-16.8, 179.99).toMap()
        val position = Similarity(1.0, 0.0, start)
        val box = areaAround(way(0, 0, 1010, 0), position)
        assertEquals(180.0, box.east)
        assertTrue(box.west < 179.99)
        val high = Similarity(1.0, 0.0, GeoPoint(84.99999, 2.0).toMap())
        assertEquals(85.0, areaAround(way(0, 0, 1010, 0), high).north)
        assertEquals(RouteFailure.TOO_LARGE, assertFailsWith<RouteException> {
            areaAround(way(0, 0, 1200, 0), position)
        }.failure)
    }

    private fun FoundRoute.offTheRoute(): Double =
        parts.flatMap { it.points }.map { it.toMap() }.distanceTo(route.map(truth::toMap)) * origin.groundScale

    private fun List<Corner>.onEarth() = Trail(map { truth.toMap(it).toGeo() })

    private fun crossing() = way(300, 100, 320, 500).onEarth()

    /** Has the same shape as the route, but is further away from the guess. */
    private fun parallel() = route.map { it + Corner(0.0, 60.0) }.onEarth()
}
