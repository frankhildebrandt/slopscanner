package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.writeText
import kotlinx.coroutines.test.runTest
import okio.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RoutePackageTest {
    private val file = newFolder() / "map.zip"
    private val area = Area(46.52, 8.38, 46.58, 8.42)
    private val rules = listOf("{}", """{"access":"private"}""", """{"oneway:foot":"yes","sac_scale":"alpine_hiking"}""", """{"access":"yes"}""")

    private fun open(vararg trails: PackedTrail, names: Map<String, GeoPoint> = emptyMap()): RoutePackage {
        writePackage(file, names, trails.toList(), rules)
        return RoutePackage(file)
    }

    @Test
    fun `names are found even if they are misread`() = runTest {
        val map = open(names = mapOf("Biberkopf" to GeoPoint(46.6, 8.4), "Ober Biberalp" to GeoPoint(46.55, 8.41), "Ури" to GeoPoint(46.8, 8.6)))
        for (read in listOf("Biberkopf", "BIBERKOPF", "Bibérkopf", "Biberkoof")) {
            assertEquals(listOf(GeoPoint(46.6, 8.4)), map.findPlaces(read), read)
        }
        assertEquals(listOf(GeoPoint(46.55, 8.41)), map.findPlaces("GOberbiberalb"))
        for (read in listOf("Biber", "Biberhorn", "Урс")) assertEquals(emptyList(), map.findPlaces(read), read)
        assertEquals("2026-12-27", map.date)
    }

    @Test
    fun `trails are read from all cells in the area`() = runTest {
        val map = open(
            PackedTrail(listOf(Joint(839_000, 4_652_000), Joint(840_000, 4_652_500), Joint(840_100, 4_652_450))),
            PackedTrail(listOf(Joint(840_000, 4_655_000), Joint(840_010, 4_655_010))),
            PackedTrail(listOf(Joint(850_000, 4_655_000), Joint(850_010, 4_655_010))),
        )
        assertEquals(
            listOf(
                listOf(GeoPoint(46.52, 8.39), GeoPoint(46.525, 8.4), GeoPoint(46.5245, 8.401)),
                listOf(GeoPoint(46.55, 8.4), GeoPoint(46.5501, 8.4001)),
            ),
            map.findTrails(area).map { it.points },
        )
    }

    @Test
    fun `rules are kept for both directions and for single gates`() = runTest {
        val points = listOf(Joint(839_000, 4_652_000), Joint(839_100, 4_652_000), Joint(839_200, 4_652_000))
        val trail = open(PackedTrail(points, rule = 2, gates = mapOf(1 to 1, 2 to 3))).findTrails(area).single()
        assertEquals(TrailInfo(TrailDifficulty.ALPINE_HIKING), trail.info)
        assertEquals(TrailInfo(TrailDifficulty.ALPINE_HIKING, access = TrailAccess.CLOSED), trail.reverse)
        assertEquals(mapOf(trail.nodes[1] to TrailInfo(access = TrailAccess.RESTRICTED)), trail.notices.mapKeys { it.key as Long? })
    }

    @Test
    fun `trails are joined at a junction but not at a bridge`() = runTest {
        fun crossing(isJoined: Boolean) = open(
            PackedTrail(listOf(Joint(839_000, 4_652_100), Joint(839_100, 4_652_100, isJoined), Joint(839_200, 4_652_100))),
            PackedTrail(listOf(Joint(839_100, 4_652_000), Joint(839_100, 4_652_100, isJoined), Joint(839_100, 4_652_200))),
        )
        for (isJoined in listOf(true, false)) {
            val (first, second) = crossing(isJoined).findTrails(area)
            assertEquals(isJoined, first.nodes[1] == second.nodes[1])
            assertEquals(if (isJoined) 5 else 6, (first.nodes + second.nodes).distinct().size)
        }
    }

    @Test
    fun `an area that is too large is refused`() = runTest {
        val failure = assertFailsWith<RouteException> { open().findTrails(Area(46.0, 7.0, 47.0, 8.0)) }.failure
        assertEquals(RouteFailure.TOO_LARGE, failure)
    }

    @Test
    fun `something else is no package`() {
        file.writeText("Not found")
        assertFailsWith<IOException> { RoutePackage(file) }
    }
}
