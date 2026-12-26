package io.hildebrandt.slopscanner.route

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

internal val testTrailLabels = TrailLabels("Closed", "Restricted", "Conditional", "Via ferrata", "T1", "T2", "T3", "T4", "T5", "T6")

class GpxWriterTest {
    private val trail = part(true, GeoPoint(46.5, 8.25), GeoPoint(46.501, 8.2512345678))
    private val gap = part(false, GeoPoint(46.501, 8.2512345678), GeoPoint(46.502, 8.252))
    private val labels = TrailLabels(
        "Gesperrt", "Eingeschränkt", "Zeit & <Zugang>", "Klettersteig",
        "T1 Wandern", "T2", "T3 Bergwandern", "T4", "T5", "T6 Alpinwandern",
    )

    @Test
    fun `every gap is a segment of its own with a waypoint at its start`() {
        val gpx = FoundRoute(listOf(trail, gap), 0.5).toGpx(GpxTexts("Tour", "Careful", "Gap", testTrailLabels))
        val expected = """
            <?xml version="1.0" encoding="UTF-8"?>
            <gpx version="1.1" creator="Slopscanner" xmlns="http://www.topografix.com/GPX/1/1">
            <metadata><name>Tour</name><desc>Careful Route reconstructed from a user-provided map image. Route geometry matched against OpenStreetMap data. Map data © OpenStreetMap contributors, available under the Open Database License (ODbL) 1.0. https://www.openstreetmap.org/copyright</desc>
            <link href="https://www.openstreetmap.org/copyright"><text>© OpenStreetMap contributors</text></link>
            <link href="https://opendatacommons.org/licenses/odbl/1-0/"><text>Open Database License 1.0</text></link></metadata>
            <wpt lat="46.501000" lon="8.251235"><name>Gap 1</name></wpt>
            <trk><name>Tour</name>
            <src>Map matching using © OpenStreetMap contributors (ODbL 1.0)</src>
            <trkseg>
            <trkpt lat="46.500000" lon="8.250000"></trkpt>
            <trkpt lat="46.501000" lon="8.251235"></trkpt>
            </trkseg>
            <trkseg>
            <trkpt lat="46.501000" lon="8.251235"></trkpt>
            <trkpt lat="46.502000" lon="8.252000"></trkpt>
            </trkseg>
            </trk></gpx>

        """.trimIndent()
        assertEquals(expected, gpx)
        val easy = trail.copy(info = TrailInfo(difficulty = TrailDifficulty.HIKING))
        assertEquals(expected, FoundRoute(listOf(easy, gap), 0.5).toGpx(GpxTexts("Tour", "Careful", "Gap", labels)))
    }

    @Test
    fun `warnings keep their map numbers and distances even when an app only reads the track`() {
        val points = (0..5).map { GeoPoint(0.0, it / 1000.0) }
        val permit = TrailInfo(difficulty = TrailDifficulty.DEMANDING_MOUNTAIN_HIKING, access = TrailAccess.RESTRICTED)
        val closed = TrailInfo(access = TrailAccess.CLOSED)
        val climb = TrailInfo(difficulty = TrailDifficulty.DIFFICULT_ALPINE_HIKING, viaFerrata = true)
        val parts = listOf(
            part(false, points[0], points[1]).copy(info = permit),
            part(false, points[1], points[2]),
            part(false, points[2], points[3]).copy(info = closed),
            part(true, points[3], points[4]).copy(info = climb),
            part(true, points[4], points[5]).copy(info = climb),
        )
        val gpx = FoundRoute(parts, 0.5).toGpx(GpxTexts("Tour", "Stand 2026-03-07", "Lücke", labels))
        val notices = """
            <wpt lat="0.000000" lon="0.001000"><name>Lücke 1</name></wpt>
            <wpt lat="0.000000" lon="0.000000"><name>1 · Eingeschränkt · T3 Bergwandern</name><desc>0–111 m</desc></wpt>
            <wpt lat="0.000000" lon="0.002000"><name>2 · Gesperrt</name><desc>223–334 m</desc></wpt>
            <wpt lat="0.000000" lon="0.003000"><name>3 · Klettersteig · T6 Alpinwandern</name><desc>334–557 m</desc></wpt>
            <trk><name>Tour</name>
            <desc>Stand 2026-03-07
            1 · Eingeschränkt · T3 Bergwandern · 0–111 m
            2 · Gesperrt · 223–334 m
            3 · Klettersteig · T6 Alpinwandern · 334–557 m</desc>
        """.trimIndent()
        assertEquals(notices, gpx.substringAfter("</metadata>\n").substringBefore("\n<src>"))
        assertContains(gpx, "<src>Map matching using © OpenStreetMap contributors (ODbL 1.0)</src>\n<trkseg>")
    }

    @Test
    fun `a continuous walk keeps one segment across grade changes and breaks at a closed gate`() {
        val points = (0..5).map { GeoPoint(0.0, it / 1000.0) }
        val mountain = TrailInfo(difficulty = TrailDifficulty.MOUNTAIN_HIKING)
        val alpine = TrailInfo(difficulty = TrailDifficulty.ALPINE_HIKING)
        val parts = listOf(
            part(true, points[0], points[1]).copy(info = mountain),
            part(true, points[1], points[2]).copy(info = alpine),
            part(false, points[2], points[2]).copy(info = TrailInfo(access = TrailAccess.CLOSED)),
            part(true, points[2], points[3]),
            part(true, points[4], points[5]),
        )
        val gpx = FoundRoute(parts, 0.5).toGpx(GpxTexts("Tour", "Caution", "Gap", testTrailLabels))
        val segments = gpx.split("<trkseg>").drop(1)
        assertEquals(listOf(3, 2, 2), segments.map { it.split("<trkpt ").size - 1 })
        assertEquals(3, gpx.split("</trkseg>").size - 1)
        assertContains(gpx, "<name>1 · T2</name>")
        assertContains(gpx, "<name>2 · T4</name>")
        assertContains(gpx, "<name>3 · Closed</name><desc>223 m</desc>")
    }

    @Test
    fun `conditions and localized warnings stay plain text in both waypoint and track`() {
        val info = TrailInfo(access = TrailAccess.CONDITIONAL, condition = "no @ (x < 3 & y > 1) · Mo-Fr 09:00-17:00")
        val route = FoundRoute(listOf(trail.copy(info = info)), 0.5)
        val gpx = route.toGpx(GpxTexts("Tour", "A & B", "Lücke", labels))
        val name = "1 · Zeit &amp; &lt;Zugang&gt;"
        val condition = "no @ (x &lt; 3 &amp; y &gt; 1) · Mo-Fr 09:00-17:00"
        assertContains(gpx.substringBefore("<trk>"), "<name>$name</name><desc>0–146 m · $condition</desc></wpt>")
        assertContains(gpx.substringAfter("<trk>"), "<desc>A &amp; B\n$name · 0–146 m · $condition</desc>")
    }

    @Test
    fun `names cannot break the file`() {
        val gpx = FoundRoute(listOf(trail), 0.5).toGpx(GpxTexts("Tom & <Jerry>\u0001", "]]> \"quoted\"", "Gap", testTrailLabels))
        assertContains(gpx, "<name>Tom &amp; &lt;Jerry&gt;</name><desc>]]&gt; \"quoted\" ")
    }

    @Test
    fun `places near the equator and in the south are written without an exponent`() {
        val gpx = FoundRoute(listOf(part(true, GeoPoint(-0.0000123, 0.0000004), GeoPoint(-33.8, -70.5))), 0.5).toGpx(GpxTexts("", "", "", testTrailLabels))
        assertContains(gpx, "lat=\"-0.000012\" lon=\"0.000000\"")
        assertContains(gpx, "lat=\"-33.800000\" lon=\"-70.500000\"")
    }

    private fun part(isOnTrail: Boolean, vararg points: GeoPoint) = RoutePart(points.toList(), emptyList(), isOnTrail)
}
