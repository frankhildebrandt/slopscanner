package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlinx.coroutines.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RouteTracerTest {
    private val bend = way(40, 250, 90, 120, 200, 60, 340, 90, 360, 240)

    @Test
    fun `a newer tap can interrupt the expensive part of tracing`() {
        var checks = 0
        assertFailsWith<CancellationException> {
            traceLine(PaintedMap().line(bend).toPixels(), bend) {
                if (++checks == 10) throw CancellationException("new tap")
            }
        }
    }

    @Test
    fun `a line is followed around its bends`() = assertFollows(bend, PaintedMap().line(bend), taps = way(40, 250, 200, 60, 360, 240))

    @Test
    fun `dashes belong together`() = assertFollows(bend, PaintedMap().line(bend, dash = 9.0), taps = way(40, 250, 90, 120, 200, 60, 360, 240))

    @Test
    fun `other lines that cross the route or run beside it are ignored`() {
        val map = PaintedMap()
            .line(way(40, 262, 104, 128, 200, 74, 330, 100, 372, 240), ROAD_BLACK)
            .line(bend)
            .line(way(150, 0, 160, 299), RIVER_BLUE)
        assertFollows(bend, map, taps = way(40, 250, 200, 60, 360, 240))
    }

    @Test
    fun `a tap next to the line means the line`() = assertFollows(bend, PaintedMap().line(bend), taps = way(40, 250, 206, 71, 360, 240))

    @Test
    fun `more taps lead around a loop instead of taking the shortcut`() {
        val loop = way(40, 150, 150, 150, 150, 40, 280, 40, 280, 150, 150, 150)
        val map = PaintedMap().line(loop).line(way(280, 150, 370, 150))
        val route = loop.dropLast(1) + way(370, 150)
        assertFollows(route, map, taps = way(40, 150, 150, 90, 215, 40, 280, 100, 370, 150))
        val direct = traceLine(map.toPixels(), way(40, 150, 100, 150, 370, 150)).points
        assertTrue(direct.distanceTo(way(40, 150, 370, 150)) < 6, "Without them, the direct way is taken")
    }

    @Test
    fun `a round trip has one leg for each tap`() {
        val round = way(60, 60, 340, 60, 340, 240, 60, 240, 60, 60)
        val traced = traceLine(PaintedMap().line(round).toPixels(), way(60, 60, 340, 150, 200, 240, 60, 60))
        assertEquals(3, traced.legs.size)
        assertTrue(round.evenly(5.0).distanceTo(traced.points) < 8)
    }

    @Test
    fun `taps outside of the map and on empty paper do no harm`() {
        val traced = traceLine(PaintedMap().toPixels(), listOf(Corner(-20.0, -5.0), Corner(200.0, 150.0), Corner(900.0, 900.0)))
        assertEquals(Corner(0.0, 0.0) to Corner(399.0, 299.0), traced.points.first() to traced.points.last())
    }

    @Test
    fun `two taps do not tell the color`() {
        assertFailsWith<IllegalArgumentException> { traceLine(PaintedMap().toPixels(), way(0, 0, 10, 10)) }
    }

    private fun assertFollows(route: List<Corner>, map: PaintedMap, taps: List<Corner>) {
        val traced = traceLine(map.toPixels(), taps).points
        assertTrue(traced.distanceTo(route) < 6, "It leaves the route by ${traced.distanceTo(route)} pixels")
        assertTrue(route.evenly(5.0).distanceTo(traced) < 8, "It misses ${route.evenly(5.0).distanceTo(traced)} pixels")
    }
}
