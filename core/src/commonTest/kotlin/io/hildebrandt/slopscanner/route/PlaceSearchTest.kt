package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.storage.newFolder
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

@OptIn(ExperimentalCoroutinesApi::class)
class PlaceSearchTest {
    private val folder = newFolder()

    @Test
    fun `places without a usable position are left out`() = assertEquals(listOf(GeoPoint(46.5, 8.6)), parsePlaces(ANSWER).map { it.point })

    @Test
    fun `something else than a list of places is a failure of the service`() {
        for (answer in listOf("", "<html>", "{}", "{\"error\":\"no\"}", "[1,2]", "[{\"lat\":")) {
            assertEquals(RouteFailure.SERVICE_FAILED, assertFailsWith<RouteException>(answer) { parsePlaces(answer) }.failure)
        }
    }

    @Test
    fun `names are asked for slowly and only once`() = runTest {
        val web = answering(ANSWER)
        val search = search(web)
        listOf("Realp", "Göschenen & Co", "Realp").forEach { search.find(it) }
        assertEquals(1_100, currentTime)
        assertEquals(
            listOf("https://example.org/search?q=Realp&format=jsonv2&limit=40", "https://example.org/search?q=G%C3%B6schenen%20%26%20Co&format=jsonv2&limit=40"),
            web.requests,
        )
        search(web).find("Realp")
        assertEquals(2, web.requests.size)
    }

    @Test
    fun `a busy service is not asked again`() = runTest {
        for (status in listOf(429, 503, 504)) {
            val web = answering(null, status)
            assertEquals(RouteFailure.BUSY, assertFailsWith<RouteException> { search(web).find("Airolo") }.failure)
            assertEquals(1, web.requests.size)
        }
    }

    @Test
    fun `a broken answer is not kept`() = runTest {
        assertFailsWith<RouteException> { search(answering("<html>")).find("Airolo") }
        assertEquals(1, search(answering(ANSWER)).find("Airolo").size)
    }

    private fun TestScope.search(web: WebClient) =
        NominatimSearch(web, "https://example.org/search", AnswerCache(folder), Pace(1_100.milliseconds, testTimeSource))
}
