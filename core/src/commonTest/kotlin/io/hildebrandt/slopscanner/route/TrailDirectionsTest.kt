package io.hildebrandt.slopscanner.route

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrailDirectionsTest {
    private val closed = TrailInfo(access = TrailAccess.CLOSED)
    private val open = TrailInfo()

    @Test
    fun `the same way without tags cannot hide a closure on either a short or a subdivided edge`() {
        for (end in listOf(410, 600)) {
            val tagged = Trail(way(400, 0, end, 0), listOf(1L, 2L), closed)
            val duplicate = Trail(way(end, 0, 400, 0), listOf(2L, 1L))
            for (trails in listOf(listOf(tagged, duplicate), listOf(duplicate, tagged))) {
                val network = TrailNetwork(trails)
                assertEquals(if (end == 410) 2 else 11, network.places.size)
                assertDirections(network, closed, closed)
            }
        }
    }

    @Test
    fun `a way recorded backwards contributes its reverse rules to the outward journey`() {
        val outward = TrailInfo(TrailDifficulty.MOUNTAIN_HIKING)
        val returnOnly = TrailInfo(TrailDifficulty.ALPINE_HIKING, viaFerrata = true, access = TrailAccess.RESTRICTED)
        val seasonal = TrailInfo(access = TrailAccess.CONDITIONAL, condition = "no @ (Nov-Apr)")
        val along = Trail(way(0, 0, 100, 0), info = outward, reverse = closed)
        val against = Trail(way(100, 0, 0, 0), info = returnOnly, reverse = seasonal)
        for (trails in listOf(listOf(along, against), listOf(against, along))) {
            val expected = seasonal.copy(difficulty = TrailDifficulty.MOUNTAIN_HIKING)
            assertDirections(TrailNetwork(trails), expected, returnOnly.copy(access = TrailAccess.CLOSED))
        }
    }

    @Test
    fun `duplicate restrictions keep the highest grade and the distinct conditions in either order`() {
        val path = way(10, 0, 20, 0)
        val first = Trail(path, info = TrailInfo(TrailDifficulty.DEMANDING_ALPINE_HIKING, access = TrailAccess.CONDITIONAL, condition = "no @ wet"))
        val second = Trail(path, info = TrailInfo(TrailDifficulty.HIKING, viaFerrata = true, access = TrailAccess.RESTRICTED, condition = "no @ snow"))
        val merged = TrailInfo(TrailDifficulty.DEMANDING_ALPINE_HIKING, true, TrailAccess.RESTRICTED, "no @ snow · no @ wet")
        for (trails in listOf(listOf(first, second, first), listOf(second, first, second))) {
            assertDirections(TrailNetwork(trails), merged, merged)
        }
        val long = first.copy(info = first.info.copy(condition = "x".repeat(255)))
        val network = TrailNetwork(listOf(long, second))
        val rule = network.neighbours(0).single().info.condition.orEmpty()
        assertTrue(rule.length <= 255 && rule.endsWith("…"))
    }

    @Test
    fun `a gate stays on its own level and never spreads along an edge or onto a crossing`() {
        val gate = 5_000_000_000L
        val bridge = gate + 4_294_967_296L
        val path = Trail(way(-60, 0, 0, 0, 60, 0), listOf(1L, gate, 2L), notices = mapOf(gate to closed))
        val over = Trail(way(0, -60, 0, 0, 0, 60), listOf(3L, bridge, 4L))
        val other = Trail(way(-50, -50, 50, 50), listOf(5L, 6L))
        val network = TrailNetwork(listOf(path, over, other))
        val crossing = network.places.indices.filter { network.places[it].x == 0.0 && network.places[it].y == 0.0 }
        assertEquals(3, crossing.size)
        assertEquals(listOf(closed), network.places.indices.mapNotNull(network::noticeAt))
        for (node in crossing) {
            val neighbours = network.neighbours(node)
            assertEquals(2, neighbours.size)
            if (neighbours.all { network.places[it.to].y == 0.0 }) assertEquals(closed, network.noticeAt(node))
            else assertNull(network.noticeAt(node))
        }
        assertTrue(network.places.indices.all { i -> network.neighbours(i).all { it.info == open } })
    }

    /** Walk every small step of a straight path, checking that no duplicate or dead end survived. */
    private fun assertDirections(network: TrailNetwork, outward: TrailInfo, back: TrailInfo) {
        val ordered = network.places.indices.sortedBy { network.places[it].x }
        for ((index, place) in ordered.withIndex()) {
            val previous = ordered.getOrNull(index - 1)
            val next = ordered.getOrNull(index + 1)
            val steps = network.neighbours(place)
            assertEquals(listOfNotNull(previous, next).sorted(), steps.map { it.to }.sorted())
            for (step in steps) assertEquals(if (step.to == next) outward else back, step.info)
        }
    }
}
