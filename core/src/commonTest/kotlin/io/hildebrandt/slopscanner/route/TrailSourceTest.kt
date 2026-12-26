package io.hildebrandt.slopscanner.route

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

private const val USUAL = "https://example.org/api"
private const val SPARE = "https://spare.example.org/api"

class TrailSourceTest {
    private val area = Area(46.50012, 8.40049, 46.55012, 8.50049)

    @Test
    fun `unknown points break a trail and isolated points are left out`() {
        val answer = """{"version":0.6,"elements":[
            {"type":"way","id":1,"geometry":[{"lat":46.5,"lon":8.4},null,{"lat":46.6,"lon":8.5}]},
            {"type":"way","id":2,"geometry":[{"lat":46.5,"lon":8.4}]},
            {"type":"way","id":3},
            {"type":"way","id":4,"geometry":[null,{"lat":46.5,"lon":8.4},{"lat":46.5,"lon":8.5},null,null,
              {"lat":46.6,"lon":8.5},{"lat":46.6,"lon":8.6},{"lat":146.5,"lon":8.4},
              {"lat":46.7,"lon":8.6},{"lat":46.5},{},{"lat":46.7,"lon":8.7}]}
        ]}"""
        val first = listOf(GeoPoint(46.5, 8.4), GeoPoint(46.5, 8.5))
        val second = listOf(GeoPoint(46.6, 8.5), GeoPoint(46.6, 8.6))
        assertEquals(listOf(Trail(first), Trail(second)), parseTrails(answer))
    }

    @Test
    fun `a way just outside the cropped box cannot wrap around the globe`() {
        val answer = """{"elements":[{"nodes":[11,12,13,14],"geometry":[
          {"lat":42,"lon":179.99},{"lat":42,"lon":179.999},
          {"lat":42,"lon":-179.999},{"lat":42,"lon":-179.99}
        ]}]}"""
        assertEquals(listOf(listOf(11L, 12L), listOf(13L, 14L)), parseTrails(answer).map { it.nodes })
    }

    @Test
    fun `node IDs and trail restrictions stay with their points across gaps in the geometry`() {
        val answer = """{"elements":[{"nodes":[11,5000000000,13,14,15,9294967296,17],
            "tags":{"highway":"path","sac_scale":"alpine_hiking","foot":"private"},"geometry":[
            null,{"lat":46.5,"lon":8.4},{"lat":46.5,"lon":8.5},null,
            {"lat":46.6,"lon":8.5},{"lat":46.6,"lon":8.6},null
        ]}]}"""
        val info = TrailInfo(difficulty = TrailDifficulty.ALPINE_HIKING, access = TrailAccess.RESTRICTED)
        val before = Trail(listOf(GeoPoint(46.5, 8.4), GeoPoint(46.5, 8.5)), listOf(5_000_000_000L, 13L), info)
        val after = Trail(listOf(GeoPoint(46.6, 8.5), GeoPoint(46.6, 8.6)), listOf(15L, 9_294_967_296L), info)
        assertEquals(listOf(before, after), parseTrails(answer))
    }

    @Test
    fun `a gate applies at its node ID only regardless of element order or overlapping geometry`() {
        val way = """{"type":"way","nodes":[1,5000000000,3],"geometry":[
            {"lat":46.5,"lon":8.4},{"lat":46.6,"lon":8.5},{"lat":46.7,"lon":8.6}]}"""
        val crossing = way.replace("5000000000", "9294967296")
        val gate = """{"type":"node","id":5000000000,"tags":{"barrier":"gate","foot":"no"}}"""
        val other = """{"type":"node","id":9294967296,"tags":{"barrier":"gate","access":"private","foot":"yes"}}"""
        val nearby = """{"type":"node","id":42,"lat":46.6,"lon":8.5,"tags":{"foot":"private"}}"""
        val bareGate = """{"type":"node","id":3,"tags":{"barrier":"gate"}}"""
        for (elements in listOf("$way,$crossing,$gate", "$gate,$way,$crossing")) {
            val trails = parseTrails("""{"elements":[$elements,$other,$nearby,$bareGate]}""")
            assertEquals(2, trails.size)
            assertEquals(TrailInfo(), trails[0].info)
            assertEquals(mapOf(5_000_000_000L to TrailInfo(access = TrailAccess.CLOSED)), trails[0].notices)
            assertEquals(emptyMap(), trails[1].notices)
        }
    }

    @Test
    fun `a point warning cannot migrate to a neighbouring segment across missing geometry`() {
        val answer = """{"elements":[
            {"type":"node","id":2,"tags":{"foot:conditional":"no @ wet"}},
            {"type":"node","id":3,"tags":{"access":"no"}},
            {"type":"way","nodes":[1,2,3,4,5],"geometry":[
                {"lat":46.5,"lon":8.4},{"lat":46.6,"lon":8.5},null,
                {"lat":46.6,"lon":8.6},{"lat":46.6,"lon":8.7}]}]}"""
        val (first, last) = parseTrails(answer)
        assertEquals(mapOf(2L to TrailInfo(access = TrailAccess.CONDITIONAL, condition = "no @ wet")), first.notices)
        assertEquals(emptyMap(), last.notices)
        assertEquals(emptyMap(), parseTrails(answer.replace("1,2,3,4,5", "1,2")).first().notices)
    }

    @Test
    fun `only the area is sent and it is rounded`() = runTest {
        val forms = mutableListOf<String?>()
        val web = FakeWeb { _, form -> forms += form; WebAnswer(200, """{"elements":[]}""") }
        assertEquals(emptyList(), OverpassTrails(web, USUAL, SPARE).findTrails(area))
        val form = forms.single().orEmpty()
        val box = "(46.5,8.4,46.551,8.501)"
        assertContains(form, """way["highway"~"^(path|footway|""".urlEncoded())
        assertContains(form, """way["highway"="construction"]["construction"~"^(path|footway|""".urlEncoded())
        assertEquals(4, form.split(box.urlEncoded()).size - 1)
        assertContains(form, ")->.trails;".urlEncoded())
        assertContains(form, ".trails out body geom$box".urlEncoded())
        assertContains(form, "node(w.trails)$box".urlEncoded())
        assertContains(form, "barrier|foot|access|foot:conditional|access:conditional".urlEncoded())
        assertContains(form, "out tags;".urlEncoded())
        assertFalse("motorway" in form)
        assertFalse("\"foot\"".urlEncoded() in form)
    }

    @Test
    fun `a map of half a country is not asked for`() = runTest {
        val web = answering("""{"elements":[]}""")
        assertEquals(RouteFailure.TOO_LARGE, failure(web, Area(46.0, 8.0, 47.0, 9.0)))
        assertEquals(RouteFailure.TOO_LARGE, failure(web, Area(84.99, 8.0, 85.01, 8.01)))
        assertEquals(RouteFailure.TOO_LARGE, failure(web, Area(46.0, -180.01, 46.01, -179.99)))
        assertEquals(RouteFailure.TOO_LARGE, failure(web, Area(46.0, 179.99, 46.01, -179.99)))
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

    @Test
    fun `a busy service is never its own fallback`() = runTest {
        val web = answering(null, 429)
        val error = assertFailsWith<RouteException> { OverpassTrails(web, USUAL, USUAL).findTrails(area) }
        assertEquals(RouteFailure.BUSY, error.failure)
        assertEquals(listOf(USUAL), web.requests)
    }

    private suspend fun failure(web: WebClient, area: Area = this.area): RouteFailure =
        assertFailsWith<RouteException> { OverpassTrails(web, USUAL, SPARE).findTrails(area) }.failure
}
