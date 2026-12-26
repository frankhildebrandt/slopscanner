package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrailFollowerTest {
    private val projection = Similarity(1.0, 0.0, Corner(0.0, 0.0))
    private val closed = TrailInfo(access = TrailAccess.CLOSED)
    private val plain = TrailInfo()

    private fun follow(trails: List<Trail<Corner>>, vararg legs: List<Corner>): FoundRoute {
        val places = TrailFollower(TrailNetwork(trails), 25.0, 1.0).follow(legs.toList())
        return FoundRoute(places.toParts(projection), 0.0)
    }

    @Test
    fun `access never shifts the match off the drawn line onto a parallel detour`() {
        val direct = way(0, 0, 100, 0)
        val detour = way(0, 0, 10, 1, 90, 1, 100, 0)
        for (onLine in listOf(plain, closed)) {
            val nearby = if (onLine == closed) plain else closed
            val trails = listOf(Trail(direct, info = onLine), Trail(detour, info = nearby))
            for (network in listOf(trails, trails.reversed())) {
                val route = follow(network, direct)
                assertEquals(onLine, route.parts.single().info)
                assertTrue(route.parts.single().line.all { it.y == 0.0 })
            }
        }
    }

    @Test
    fun `the trail through the middle of the samples is still exactly on the line`() {
        val trail = listOf(Corner(0.0, 0.0)) + (5..95 step 10).map { Corner(it.toDouble(), 0.0) } + Corner(100.0, 0.0)
        val detour = way(0, 0, 10, 3, 90, 3, 100, 0)
        val route = follow(listOf(Trail(trail), Trail(detour, info = closed)), way(0, 0, 100, 0))
        assertEquals(plain, route.parts.single().info)
        assertTrue(route.fitsTrails)
    }

    @Test
    fun `a short first or last leg costs no extra change when the drawing already touches the trail`() {
        val short = way(0, 0, 20, 0)
        val long = way(20, 0, 1000, 0)
        val trails = listOf(Trail(short, info = closed), Trail(long))
        for (route in listOf(follow(trails, short, long), follow(trails, long.reversed(), short.reversed()))) {
            assertFalse(route.fitsTrails)
            assertTrue(route.gaps.isEmpty())
            assertTrue(route.geometryMatches)
            assertEquals(closed, route.report.sections.single().info)
            assertEquals(20.0, route.parts.single { it.info.blocked }.meters, 0.001)
        }
    }

    @Test
    fun `a short tagged way in the middle of an unknown stretch remains visible`() {
        val short = way(400, 0, 420, 0)
        val route = follow(listOf(Trail(short, info = closed)), way(0, 0, 1000, 0))
        assertEquals(2, route.gaps.size)
        val restriction = route.report.sections.single()
        assertEquals(400.0, restriction.fromMeters, 0.001)
        assertEquals(420.0, restriction.toMeters, 0.001)
        assertEquals(closed, restriction.info)
    }
}
