package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrailReportTest {
    private val climb = TrailInfo(TrailDifficulty.ALPINE_HIKING, viaFerrata = true)
    private val labels = TrailLabels("Closed", "Private", "Conditions", "Climb", "T1", "T2", "T3", "T4", "T5", "T6")

    private fun part(from: Int, to: Int, info: TrailInfo = TrailInfo(), gap: Boolean = false) = RoutePart(
        listOf(from, to).map { GeoPoint(46.5, 8.0 + it / 1000.0) },
        listOf(from, to).map { Corner(it / 10.0, 0.5) },
        !gap && !info.blocked,
        info,
    )

    @Test
    fun `a continuous section has one number and a gap counts towards its next occurrence`() {
        val approach = part(0, 1)
        val ascent = part(1, 2, climb)
        val crest = part(2, 4, climb)
        val gap = part(4, 5, gap = true)
        val descent = part(5, 6, climb)
        val route = FoundRoute(listOf(approach, ascent, crest, gap, descent), 0.0)
        val report = route.report
        assertTrue(report.hasWarnings && report.hasViaFerrata)
        assertFalse(report.hasRestrictions)
        assertEquals(TrailDifficulty.ALPINE_HIKING, report.highestDifficulty)
        assertEquals(listOf(1, 2), report.sections.map { it.number })
        val (first, last) = report.sections
        assertEquals(approach.meters, first.fromMeters)
        assertEquals(ascent.line.first(), first.start)
        assertEquals(ascent.points.first(), first.point)
        assertEquals(approach.meters + ascent.meters + crest.meters, first.toMeters)
        assertEquals(first.toMeters + gap.meters, last.fromMeters)
        assertEquals(route.meters, last.toMeters)
        assertEquals(descent.line.first(), last.start)
        assertEquals(descent.points.first(), last.point)
    }

    @Test
    fun `a more severe restriction is still visible after a conditional one`() {
        val rules = part(0, 1, TrailInfo(access = TrailAccess.CONDITIONAL, condition = "no @ snow"))
        val private = part(1, 2, climb.copy(access = TrailAccess.RESTRICTED))
        val closed = part(2, 3, TrailInfo(TrailDifficulty.MOUNTAIN_HIKING, access = TrailAccess.CLOSED))
        val report = TrailReport(listOf(rules, private, closed))
        assertTrue(report.hasRestrictions && report.hasBlocked)
        assertEquals(TrailAccess.CLOSED, report.access)
        assertEquals(TrailAccess.RESTRICTED, TrailReport(listOf(private, rules)).access)
        assertFalse(TrailReport(listOf(rules)).hasBlocked)
        assertEquals(listOf("Conditions", "Private · Climb · T4", "Closed · T2"), report.sections.map { labels.describe(it.info) })
        assertEquals(TrailDifficulty.ALPINE_HIKING, report.highestDifficulty)
        assertEquals("no @ snow", report.sections.first().info.condition)
    }

    @Test
    fun `T1 is distinct from an unknown grade and all six grades have a localized label`() {
        val plain = TrailReport(listOf(part(0, 1)))
        assertNull(plain.highestDifficulty)
        assertFalse(plain.hasWarnings)
        for ((index, grade) in TrailDifficulty.entries.withIndex()) {
            val report = TrailReport(listOf(part(0, 1, TrailInfo(grade))))
            assertEquals(grade, report.highestDifficulty)
            assertEquals(index > 0, report.hasWarnings)
            assertEquals("T${index + 1}", labels.grade(grade))
        }
    }
}
