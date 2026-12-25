package io.hildebrandt.slopscanner.route

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val USUAL = "https://example.org/api"
private const val SPARE = "https://spare.example.org/api"

class TrailSourceTest {
    private val area = Area(46.50012, 8.40049, 46.55012, 8.50049)

    @Test
    fun `trails are read and broken parts are left out`() {
        val answer = """{"version":0.6,"elements":[
            {"type":"way","id":1,"geometry":[{"lat":46.5,"lon":8.4},null,{"lat":46.6,"lon":8.5}]},
            {"type":"way","id":2,"geometry":[{"lat":46.5,"lon":8.4}]},
            {"type":"way","id":3},
            {"type":"way","id":4,"geometry":[{"lat":146.5,"lon":8.4},{"lat":46.5},{}]}
        ]}"""
        assertEquals(listOf(listOf(GeoPoint(46.5, 8.4), GeoPoint(46.6, 8.5))), parseTrails(answer))
    }

    @Test
    fun `only the area is sent and it is rounded`() = runTest {
        val forms = mutableListOf<String?>()
        val web = FakeWeb { _, form -> forms += form; WebAnswer(200, """{"elements":[]}""") }
        assertEquals(emptyList(), OverpassTrails(web, USUAL, SPARE).findTrails(area))
        assertContains(forms.single().orEmpty(), "(46.5,8.4,46.551,8.501)".urlEncoded())
    }

    @Test
    fun `a map of half a country is not asked for`() = runTest {
        val web = answering("""{"elements":[]}""")
        assertEquals(RouteFailure.TOO_LARGE, failure(web, Area(46.0, 8.0, 47.0, 9.0)))
        assertEquals(emptyList(), web.requests)
    }

    @Test
    fun `every way to fail has its own message`() = runTest {
        assertEquals(RouteFailure.BUSY, failure(answering(null, 429)))
        assertEquals(RouteFailure.BUSY, failure(answering(null, 504)))
        assertEquals(RouteFailure.BUSY, failure(answering("""{"elements":[],"remark":"runtime error: Query timed out"}""")))
        assertEquals(RouteFailure.BUSY, failure(FakeWeb { _, _ -> awaitCancellation() }))
        assertEquals(RouteFailure.SERVICE_FAILED, failure(answering(null, 400)))
        assertEquals(RouteFailure.SERVICE_FAILED, failure(answering("<html>")))
        assertEquals(RouteFailure.TOO_LARGE, failure(answering(null)))
    }

    @Test
    fun `the spare service is asked once and only if the usual one is busy`() = runTest {
        val busy = FakeWeb { address, _ -> if (address == USUAL) WebAnswer(504, null) else WebAnswer(200, """{"elements":[]}""") }
        assertEquals(emptyList(), OverpassTrails(busy, USUAL, SPARE).findTrails(area))
        assertEquals(listOf(USUAL, SPARE), busy.requests)

        val broken = answering(null, 400)
        assertEquals(RouteFailure.SERVICE_FAILED, failure(broken))
        assertEquals(listOf(USUAL), broken.requests)

        val allBusy = answering(null, 504)
        assertEquals(RouteFailure.BUSY, failure(allBusy))
        assertEquals(listOf(USUAL, SPARE), allBusy.requests)
    }

    private suspend fun failure(web: WebClient, area: Area = this.area): RouteFailure =
        assertFailsWith<RouteException> { OverpassTrails(web, USUAL, SPARE).findTrails(area) }.failure
}
