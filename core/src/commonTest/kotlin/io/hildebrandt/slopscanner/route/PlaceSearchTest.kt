package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.storage.files
import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.writeText
import kotlinx.coroutines.async
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds

private const val ANSWER = """[{"place_id":1,"lat":"46.5","lon":"8.6","name":"Realp"},{"lat":"x","lon":"8"},{"lon":"8"},{"lat":"99","lon":"8"},{"lat":null,"lon":"1"}]"""
private const val ADDRESS = "https://example.org/search"

@OptIn(ExperimentalCoroutinesApi::class)
class PlaceSearchTest {
    private val folder = newFolder()

    @Test
    fun `places without a usable position are left out`() = assertEquals(listOf(GeoPoint(46.5, 8.6)), parsePlaces(ANSWER).map { it.point })

    @Test
    fun `even an oversized answer supplies at most forty distinct positions in order`() {
        val items = List(100) { """{"lat":"46.5","lon":"${it / 2}"}""" }
        assertEquals(List(40) { GeoPoint(46.5, it.toDouble()) }, parsePlaces(items.joinToString(",", "[", "]")).map { it.point })
    }

    @Test
    fun `something else than a list of places is a failure of the service`() {
        for (answer in listOf("", "<html>", "{}", "{\"error\":\"no\"}", "[1,2]", "[{\"lat\":")) {
            assertEquals(RouteFailure.SERVICE_FAILED, assertFailsWith<RouteException>(answer) { parsePlaces(answer) }.failure)
        }
    }

    @Test
    fun `names are asked for slowly and only once`() = runTest {
        val web = answering(ANSWER)
        val search = search()
        listOf("Realp", "Göschenen & Co", "Realp").forEach { search.find(web, ADDRESS, it) }
        assertEquals(1_100, currentTime)
        assertEquals(
            listOf("https://example.org/search?q=Realp&format=jsonv2&limit=40", "https://example.org/search?q=G%C3%B6schenen%20%26%20Co&format=jsonv2&limit=40"),
            web.requests,
        )
        search().find(web, ADDRESS, "Realp")
        assertEquals(2, web.requests.size)
    }

    @Test
    fun `a busy service is not asked again`() = runTest {
        for (status in listOf(429, 503, 504)) {
            val web = answering(null, status)
            assertEquals(RouteFailure.BUSY, assertFailsWith<RouteException> { search().find(web, ADDRESS, "Airolo") }.failure)
            assertEquals(1, web.requests.size)
        }
    }

    @Test
    fun `a broken answer is not kept`() = runTest {
        assertFailsWith<RouteException> { search().find(answering("<html>"), ADDRESS, "Airolo") }
        assertEquals(1, search().find(answering(ANSWER), ADDRESS, "Airolo").size)
    }

    @Test
    fun `a damaged cached answer is replaced once`() = runTest {
        val web = answering(ANSWER)
        val search = search()
        search.find(web, ADDRESS, "Realp")
        files.list(folder).single().writeText("[{")
        repeat(2) { assertEquals(1, search.find(web, ADDRESS, "Realp").size) }
        assertEquals(2, web.requests.size)
    }

    @Test
    fun `a route and a hotel share one queue and do not request the same place twice`() = runTest {
        val search = search()
        val route = answering(ANSWER)
        val hotel = answering(ANSWER)
        val first = async { search.find(route, ADDRESS, "Realp") }
        val same = async { search.find(hotel, ADDRESS, "Realp") }
        assertEquals(first.await().single().point, same.await().single().point)
        assertEquals(1, route.requests.size + hotel.requests.size)
        assertEquals(0, currentTime)
        search.find(hotel, ADDRESS, "Airolo")
        assertEquals(1_100, currentTime)
    }

    private fun TestScope.search() = NominatimSearch(AnswerCache(folder), Pace(1_100.milliseconds, testTimeSource))
}
