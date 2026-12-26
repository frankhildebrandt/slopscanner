package io.hildebrandt.slopscanner.route

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrailInfoTest {
    /** Pass through the Overpass decoder, including the punctuation in its keys. */
    private fun read(vararg tags: Pair<String, String>): TrailInfo = trail(*tags).info

    private fun trail(vararg tags: Pair<String, String>): Trail<GeoPoint> {
        val fields = Json.encodeToString(tags.toMap())
        val answer = """{"elements":[{"type":"way","tags":$fields,"geometry":[{"lat":46.5,"lon":8.4},{"lat":46.5,"lon":8.5}]}]}"""
        return parseTrails(answer).single()
    }

    @Test
    fun `only the six graded SAC levels have a difficulty`() {
        val grades = listOf("hiking", "mountain_hiking", "demanding_mountain_hiking", "alpine_hiking", "demanding_alpine_hiking", "difficult_alpine_hiking")
        for ((index, grade) in grades.withIndex()) {
            assertEquals(TrailDifficulty.entries[index], read("sac_scale" to grade).difficulty)
        }
        assertNull(read("sac_scale" to "strolling").difficulty)
        assertNull(read("sac_scale" to "unknown").difficulty)
        assertEquals(TrailInfo(), read("highway" to "path", "mtb:scale" to "4", "name" to "Alpine trail"))
    }

    @Test
    fun `a via ferrata may also be tagged on a hiking path independently of its SAC grade`() {
        assertTrue(read("highway" to "via_ferrata").viaFerrata)
        assertTrue(read("highway" to "path", "via_ferrata_scale" to "0").viaFerrata)
        assertEquals(
            TrailInfo(TrailDifficulty.DEMANDING_ALPINE_HIKING, viaFerrata = true),
            read("highway" to "path", "sac_scale" to "demanding_alpine_hiking", "via_ferrata_scale" to "6"),
        )
        assertFalse(read("via_ferrata_scale" to "no").viaFerrata)
    }

    @Test
    fun `walking restrictions override general access and private ways are not open trails`() {
        assertEquals(TrailAccess.CLOSED, read("access" to "yes", "foot" to "no").access)
        assertEquals(TrailAccess.CLOSED, read("access" to "no", "foot" to "unknown").access)
        assertTrue(read("access" to "no").blocked)
        for (restriction in listOf("private", "restricted", "customers", "permit", "destination", "use_sidepath")) {
            val info = read("foot" to restriction)
            assertEquals(TrailAccess.RESTRICTED, info.access)
            assertTrue(info.blocked)
        }
        assertEquals(TrailInfo(), read("access" to "private", "foot" to "designated"))
        assertEquals(TrailInfo(), read("motor_vehicle" to "no", "bicycle:conditional" to "no @ snow"))
    }

    @Test
    fun `construction remains closed unless walking is explicitly allowed`() {
        assertEquals(TrailAccess.CLOSED, read("highway" to "construction", "construction" to "footway").access)
        assertEquals(TrailInfo(), read("highway" to "construction", "construction" to "path", "access" to "no", "foot" to "yes"))
        assertEquals(TrailInfo(), read("highway" to "path", "construction" to "minor"))
    }

    @Test
    fun `directional pedestrian rules only apply in the indicated direction`() {
        val closed = TrailInfo(access = TrailAccess.CLOSED)
        val backward = trail("foot:backward" to "no", "foot" to "yes")
        assertEquals(TrailInfo(), backward.info)
        assertEquals(closed, backward.reverse)
        val forward = trail("foot:forward" to "no", "access" to "yes")
        assertEquals(closed, forward.info)
        assertEquals(TrailInfo(), forward.reverse)
        assertNull(trail("access:forward" to "no", "foot" to "yes").reverse)
        val path = trail("access" to "no", "foot:forward" to "yes", "sac_scale" to "alpine_hiking")
        assertEquals(TrailInfo(TrailDifficulty.ALPINE_HIKING), path.info)
        assertEquals(closed.copy(difficulty = TrailDifficulty.ALPINE_HIKING), path.reverse)
        assertEquals(closed, trail("oneway:foot" to "yes").reverse)
        assertEquals(closed, trail("oneway:foot" to "-1").info)
        assertEquals(TrailInfo(), trail("oneway:foot" to "-1").reverse)
        assertNull(trail("oneway" to "yes").reverse)
    }

    @Test
    fun `walking mode outranks direction and direction outranks a non-directional condition`() {
        val towards = trail("foot:forward" to "yes", "foot:conditional" to "no @ wet")
        assertEquals(TrailInfo(), towards.info)
        assertEquals(TrailInfo(access = TrailAccess.CONDITIONAL, condition = "no @ wet"), towards.reverse)
        val down = trail("access" to "yes", "foot:backward:conditional" to "no @ snow")
        assertEquals(TrailInfo(), down.info)
        assertEquals(TrailInfo(access = TrailAccess.CONDITIONAL, condition = "no @ snow"), down.reverse)
        assertEquals(TrailInfo(), read("access:forward:conditional" to "no @ snow", "foot" to "yes"))
        assertEquals("yes @ snow", read("access:conditional" to "no @ snow", "foot:conditional" to "yes @ snow").condition)
        assertEquals(
            "foot:conditional=yes @ snow · access:conditional=no @ (Nov-Apr)",
            read("foot:conditional" to "yes @ snow", "access:conditional" to "no @ (Nov-Apr)").condition,
        )
    }

    @Test
    fun `only an actual access exception can change an explicit closure into a restricted way`() {
        val closed = read("foot" to "no", "opening_hours" to "Mo-Fr 07:00-17:00", "seasonal" to "yes")
        assertEquals(TrailAccess.CLOSED, closed.access)
        assertEquals("Mo-Fr 07:00-17:00 · seasonal=yes", closed.condition)
        assertEquals(TrailAccess.CLOSED, read("foot" to "no", "foot:conditional" to "no @ snow").access)
        assertEquals(TrailAccess.CLOSED, read("foot" to "no", "access:conditional" to "yes @ summer").access)
        assertEquals(TrailAccess.RESTRICTED, read("foot" to "no", "foot:conditional" to "no @ snow; yes @ (Jun-Sep)").access)
        assertEquals(TrailAccess.RESTRICTED, read("access" to "no", "foot:conditional" to "permit @ daylight").access)
    }

    @Test
    fun `conditional rules are displayed without deciding whether they apply now`() {
        val winter = TrailInfo(access = TrailAccess.CONDITIONAL, condition = "no @ (Nov-Apr)")
        assertFalse(winter.blocked)
        assertEquals(winter, read("access:conditional" to "no @ (Nov-Apr)"))
        assertEquals(winter, read("access:conditional" to "no @ wet", "foot" to "yes", "foot:conditional" to "no @ (Nov-Apr)"))
        assertEquals(TrailInfo(), read("access:conditional" to "no @ wet", "foot" to "yes"))
        val exception = read("access" to "no", "foot:conditional" to "yes @ (Jun-Sep)")
        assertTrue(exception.blocked)
        assertEquals("yes @ (Jun-Sep)", exception.condition)
        assertEquals(TrailInfo(), read("opening_hours" to "24/7", "seasonal" to "no"))
        assertEquals(TrailAccess.CONDITIONAL, read("seasonal" to "yes").access)
        assertEquals("Mo-Fr 07:00-17:00", read("opening_hours" to "Mo-Fr 07:00-17:00").condition)
    }

    @Test
    fun `conditions are single bounded lines even with control characters or long text`() {
        val cleaned = read("foot:conditional" to " no\n\t@\u0000\u202e(wet)  ")
        assertEquals("no @ (wet)", cleaned.condition)
        val long = "a".repeat(253) + "🌲🌲"
        assertEquals("a".repeat(253) + "…", read("foot:conditional" to long).condition)
    }
}
