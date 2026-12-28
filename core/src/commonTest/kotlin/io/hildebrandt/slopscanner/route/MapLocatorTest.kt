package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MapLocatorTest {
    private val random = Random(3)

    /** Ten meters per pixel, turned a little, in the Alps. */
    private val truth = GeoPoint(46.5, 8.5).toMap().let { middle ->
        val turn = 4 * PI / 180
        Similarity(cos(turn), sin(turn), Corner(0.0, 0.0)).changed(Corner(500.0, 400.0), middle, Corner(10 / middle.groundScale, 0.0))
    }
    private val names = way(100, 100, 850, 150, 480, 380, 150, 700, 800, 650, 520, 120)

    @Test
    fun `names that exist all over the world still tell the region`() {
        val position = assertNotNull(locate(names.map { named(it, truth.toMap(it).toGeo(), others = 15) }))
        assertNear(position)
    }

    @Test
    fun `names that are wrong or unknown are outvoted`() {
        val wrong = List(8) { NamedPlaces(label(Corner(random.nextDouble(1000.0), random.nextDouble(800.0))), places(10)) }
        val unknown = NamedPlaces(label(Corner(300.0, 300.0)), emptyList())
        assertNear(assertNotNull(locate(names.map { named(it, truth.toMap(it).toGeo(), others = 5) } + wrong + unknown)))
    }

    @Test
    fun `two names are not enough`() = assertNull(locate(names.take(2).map { named(it, truth.toMap(it).toGeo()) }))

    @Test
    fun `three rare names are enough`() = assertNear(assertNotNull(locate(names.take(3).map { named(it, truth.toMap(it).toGeo()) }, PACKAGE_AREA)))

    @Test
    fun `three common names in a small country agree by chance`() {
        val common = names.take(3).map { pixel ->
            val others = List(39) { GeoPoint(random.nextDouble(45.8, 47.8), random.nextDouble(6.0, 10.5)) }
            NamedPlaces(label(pixel), others + truth.toMap(pixel).toGeo())
        }
        assertNull(locate(common, PACKAGE_AREA))
    }

    @Test
    fun `places further away from their names still count`() {
        val far = names.take(4).map { NamedPlaces(label(it), listOf(truth.toMap(it + Corner(0.0, 35.0)).toGeo())) }
        assertNear(assertNotNull(locate(far, PACKAGE_AREA)))
    }

    @Test
    fun `a place counts only once`() {
        val twice = names.take(2).flatMap { pixel -> List(3) { named(pixel, truth.toMap(pixel).toGeo()) } }
        assertNull(locate(twice, PACKAGE_AREA))
    }

    @Test
    fun `names without a common region tell nothing`() = assertNull(locate(names.map { NamedPlaces(label(it), places(3)) }))

    @Test
    fun `nothing is known without names`() = assertNull(locate(emptyList()))

    @Test
    fun `two regions that fit equally well are no answer`() {
        val twin = Similarity(truth.real, truth.imaginary, truth.shift + Corner(500_000.0, 0.0))
        assertNull(locate(names.map { NamedPlaces(label(it), listOf(truth.toMap(it).toGeo(), twin.toMap(it).toGeo())) }))
    }

    /** Up to 60 pixels can be corrected with the trails. */
    private fun assertNear(position: Similarity) {
        val offsets = names.map { position.toMap(it).distanceTo(truth.toMap(it)) * truth.toMap(it).groundScale }
        assertTrue(offsets.max() < 600, "It is off by ${offsets.max()} meters")
        assertTrue(abs(position.angle - truth.angle) < 2, "It is turned by ${position.angle} degrees")
    }

    private fun named(pixel: Corner, place: GeoPoint, others: Int = 0) = NamedPlaces(label(pixel), places(others) + place)

    private fun places(count: Int) = List(count) { GeoPoint(random.nextDouble(-60.0, 70.0), random.nextDouble(-180.0, 180.0)) }

    /** The place is somewhere at the edge of its name, as on a real map. */
    private fun label(place: Corner): MapLabel {
        val left = place.x.toInt() + if (random.nextBoolean()) 6 else -86
        return MapLabel("Name", Box(left, place.y.toInt() - 8, left + 80, place.y.toInt() + 8))
    }
}
