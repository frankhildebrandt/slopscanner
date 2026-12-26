package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MapCalibrationTest {
    private val width = 1200
    private val height = 800
    private val center = GeoPoint(46.5, 8.5).toMap()
    private val marks = listOf(Corner(0.1, 0.3), Corner(0.9, 0.7), Corner(0.4, 0.8))

    @Test
    fun `two landmarks locate the whole rectangular photo even with north pointing down or sideways`() {
        for (degrees in listOf(-90, 0, 62, 180)) {
            val map = position(degrees)
            val anchors = marks.take(2).map { anchor(it, map) }
            val result = calibrate(anchors, width, height)
            assertNull(result.issue)
            val fitted = assertNotNull(result.position)
            for (pixel in listOf(Corner(0.0, 0.0), Corner(600.0, 400.0), Corner(1200.0, 800.0))) {
                assertTrue(fitted.toMap(pixel).distanceTo(map.toMap(pixel)) < 0.001)
            }
        }
    }

    @Test
    fun `turning the photo keeps the same places on earth`() {
        val map = position(23)
        val anchors = marks.map { anchor(it, map).copy(photo = Corner(1 - it.y, it.x)) }
        val turned = assertNotNull(calibrate(anchors, height, width).position)
        assertTrue(turned.toMap(Corner(300.0, 200.0)).distanceTo(map.toMap(Corner(200.0, 500.0))) < 0.001)
    }

    @Test
    fun `a third landmark allows small tap errors and rejects a conflicting location in any order`() {
        val map = position(65)
        val (a, b, c) = marks.map { anchor(it, map) }
        val close = c.copy(photo = c.photo + Corner(0.005, -0.003))
        val wrong = c.copy(photo = c.photo + Corner(0.15, 0.0))
        val fit = assertNotNull(calibrate(listOf(a, b, close), width, height).position)
        val error = fit.toPhoto(c.point.toMap()).distanceTo(Corner(close.photo.x * width, close.photo.y * height))
        assertTrue(error in 0.01..6.0)
        for (anchors in listOf(listOf(a, b, wrong), listOf(a, wrong, b), listOf(wrong, b, a))) {
            assertFailure(CalibrationIssue.INCONSISTENT, anchors)
        }
    }

    @Test
    fun `the baseline is checked in pixels relative to the longer edge`() {
        val map = position(15)
        val (a, b) = marks.map { anchor(it, map) }
        assertFailure(CalibrationIssue.TOO_FEW, listOf(a))
        assertFailure(CalibrationIssue.TOO_CLOSE, listOf(a, b.copy(point = a.point)))
        assertFailure(CalibrationIssue.TOO_CLOSE, listOf(a, b.copy(photo = a.photo)))
        assertFailure(CalibrationIssue.TOO_CLOSE, listOf(a, b, anchor(a.photo + Corner(0.0, 0.1), map)))
        assertNotNull(calibrate(listOf(a, anchor(a.photo + Corner(0.1, 0.0), map)), width, height).position)
    }

    @Test
    fun `implausible map scales are rejected but detailed maps work`() {
        for (meters in listOf(0.01, 500.0)) {
            assertFailure(CalibrationIssue.SCALE, marks.take(2).map { anchor(it, position(0, meters)) })
        }
        assertNotNull(calibrate(marks.map { anchor(it, position(0, 0.5)) }, width, height).position)
    }

    @Test
    fun `two places thousands of kilometers apart do not fit even when the extrapolated center is near a pole`() {
        val first = MapAnchor(Corner(0.0, 0.0), GeoPoint(0.0, 0.0))
        val second = MapAnchor(Corner(0.08, 0.0), GeoPoint(60.0, 0.0))
        assertFailure(CalibrationIssue.SCALE, listOf(first, second))
    }

    @Test
    fun `invalid landmarks and map dimensions never produce a transform`() {
        val anchors = marks.map { anchor(it, position(0)) }
        val first = anchors.first()
        for (invalid in listOf(
            first.copy(photo = Corner(-0.1, 0.0)), first.copy(photo = Corner(0.0, Double.NaN)),
            first.copy(point = GeoPoint(89.0, 8.0)), first.copy(point = GeoPoint(40.0, Double.POSITIVE_INFINITY)),
        )) assertFailure(CalibrationIssue.INCONSISTENT, listOf(first, invalid))
        assertFailure(CalibrationIssue.INCONSISTENT, anchors + first)
        assertNull(calibrate(anchors, 0, height).position)
        assertNull(calibrate(anchors, width, -1).position)
    }

    @Test
    fun `decimal degrees accept decimal commas and compass directions`() {
        assertEquals(GeoPoint(47.25, -8.5), parseMapPoint(" 47,25° N ", "W 8,5"))
        assertEquals(GeoPoint(-47.25, 8.5), parseMapPoint("s47.25º", "8.5e"))
        assertEquals(GeoPoint(-47.25, 8.5), parseMapPoint("−47,25", "+8.5"))
        assertEquals(GeoPoint(-85.0, 180.0), parseMapPoint("-85 S", "180°E"))
    }

    @Test
    fun `editing an existing coordinate pair never needs scientific notation`() {
        val anchor = MapAnchor(marks.first(), GeoPoint(-0.000002, 8.516))
        assertEquals("-0.000002, 8.516000", anchor.coordinates)
        assertEquals(anchor.point, parseMapCoordinates(anchor.coordinates))
    }

    @Test
    fun `a direction must match the coordinate and its sign`() {
        for (latitude in listOf("", "-85.1", "NaN", "1e1", "52E", "N52S", "N-52", "+52 S", "52,3.8", "52° 30′", "5 2")) {
            assertNull(parseMapPoint(latitude, "7.4"), latitude)
        }
        for (longitude in listOf("-180.1", "Infinity", "8.4N", "E-10", "+7W", "7.4° E E")) {
            assertNull(parseMapPoint("47.5", longitude), longitude)
        }
    }

    @Test
    fun `a pasted pair uses latitude first and distinguishes decimal commas from separators`() {
        for (text in listOf(
            "47.25, -8.5", "47.25,-8.5", "47,25; -8,5", "47,25 -8,5", "47,25, -8,5",
            "47,25° N 8,5° W", "N 47.25, W 8.5", "47,25\n−8,5", "47.25\u202f°N\u00a08.5°W",
        )) assertEquals(GeoPoint(47.25, -8.5), parseMapCoordinates(text), text)
        assertEquals(GeoPoint(47.0, 8.0), parseMapCoordinates("47, 8"))
    }

    @Test
    fun `ambiguous or incomplete coordinates are not silently split or truncated`() {
        for (text in listOf("", "47,8", "N47,8", "-47,8", "47,5,8,7", "47.5, 8.4, 1", "47;8;12", "47 8 12", "47.5,", "86, 8", "47°N 181°E")) {
            assertNull(parseMapCoordinates(text), text)
        }
    }

    private fun assertFailure(expected: CalibrationIssue, anchors: List<MapAnchor>) {
        val result = calibrate(anchors, width, height)
        assertEquals(expected, result.issue)
        assertNull(result.position)
    }

    private fun position(degrees: Int, metersPerPixel: Double = 5.0): Similarity {
        val radians = degrees * PI / 180
        val scale = metersPerPixel / center.groundScale
        return Similarity(cos(radians), sin(radians), Corner(0.0, 0.0))
            .changed(Corner(width / 2.0, height / 2.0), center, Corner(scale, 0.0))
    }

    private fun anchor(photo: Corner, map: Similarity) = MapAnchor(photo, map.toMap(Corner(photo.x * width, photo.y * height)).toGeo())
}
