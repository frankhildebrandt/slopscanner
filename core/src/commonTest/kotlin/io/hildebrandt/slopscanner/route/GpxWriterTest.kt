package io.hildebrandt.slopscanner.route

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class GpxWriterTest {
    private val trail = part(true, GeoPoint(46.5, 8.25), GeoPoint(46.501, 8.2512345678))
    private val gap = part(false, GeoPoint(46.501, 8.2512345678), GeoPoint(46.502, 8.252))

    @Test
    fun `every gap is a segment of its own with a waypoint at its start`() {
        val gpx = FoundRoute(listOf(trail, gap), 0.5).toGpx(GpxTexts("Tour", "Careful", "Gap"))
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
    }

    @Test
    fun `names cannot break the file`() {
        val gpx = FoundRoute(listOf(trail), 0.5).toGpx(GpxTexts("Tom & <Jerry>\u0001", "]]> \"quoted\"", "Gap"))
        assertContains(gpx, "<name>Tom &amp; &lt;Jerry&gt;</name><desc>]]&gt; \"quoted\" ")
    }

    @Test
    fun `places near the equator and in the south are written without an exponent`() {
        val gpx = FoundRoute(listOf(part(true, GeoPoint(-0.0000123, 0.0000004), GeoPoint(-33.8, -70.5))), 0.5).toGpx(GpxTexts("", "", ""))
        assertContains(gpx, "lat=\"-0.000012\" lon=\"0.000000\"")
        assertContains(gpx, "lat=\"-33.800000\" lon=\"-70.500000\"")
    }

    private fun part(isOnTrail: Boolean, vararg points: GeoPoint) = RoutePart(points.toList(), emptyList(), isOnTrail)
}
