package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.toPhoto
import io.hildebrandt.slopscanner.page.width
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.PhotoSource
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.TextLocator
import io.hildebrandt.slopscanner.recognition.Word
import io.hildebrandt.slopscanner.session.Scanner
import io.hildebrandt.slopscanner.session.UnusedPlatform
import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.readText
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.IOException

private const val WIDTH = 1000
private const val HEIGHT = 800

@OptIn(ExperimentalCoroutinesApi::class)
class OpenRouteTest {
    private val folder = newFolder()
    private val origin = GeoPoint(46.6, 8.4).toMap()
    private val truth = Similarity(10 / origin.groundScale, 0.0, origin)
    private val line = List(80) { Corner(100.0 + 10 * it, 400 + 120 * sin(it / 9.0) + 30 * sin(it / 3.1)) }
    private val taps = listOf(line.first(), line[30], line[55], line.last()).map { Corner(it.x / WIDTH, it.y / HEIGHT) }
    private val names = mapOf("Realp" to Corner(150.0, 150.0), "Airolo" to Corner(850.0, 200.0), "Oberwald" to Corner(200.0, 700.0), "Hospental" to Corner(800.0, 650.0))

    @BeforeTest
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun `a tapped route is found on earth and written to a file`() = runTest(timeout = 60.seconds) {
        val web = FakeWeb { address, _ -> WebAnswer(200, answerTo(address)) }
        val route = OpenRoute(folder / "map.jpg", scanner(web), backgroundScope)
        taps.take(2).forEach(route::tap)
        assertEquals(true to emptyList(), route.state.value.run { needsTaps to line })
        taps.drop(2).forEach(route::tap)
        val traced = route.state.first { it.canSearch }
        assertTrue(traced.line.map { Corner(it.x * WIDTH, it.y * HEIGHT) }.distanceTo(line) < 6)
        assertEquals(emptyList(), web.requests, "Nothing is sent before the search")

        route.search()
        val found = assertNotNull(route.state.first { it.route != null || it.failure != null }.route)
        assertTrue(found.fitsTrails)
        assertTrue(found.parts.flatMap { it.line }.map { Corner(it.x * WIDTH, it.y * HEIGHT) }.distanceTo(line) < 6)
        assertEquals(1 + names.size + 1, web.requests.size)

        val file = route.export("Tour", GpxTexts("Tour", "Careful", "Gap"))
        assertEquals("Tour.gpx", file.name)
        assertContains(file.readText(), "<trkpt lat=\"46.")

        route.tap(taps.first())
        assertNotNull(route.state.value.route)
        route.undo()
        assertEquals(null to taps, route.state.value.run { this.route to this.taps })
        assertTrue(route.state.value.canSearch)
    }

    @Test
    fun `without a connection the line stays`() = runTest(timeout = 60.seconds) {
        val route = OpenRoute(folder / "map.jpg", scanner(FakeWeb { _, _ -> throw IOException("offline") }), backgroundScope)
        taps.forEach(route::tap)
        route.state.first { it.canSearch }
        route.search()
        val state = route.state.first { it.failure != null }
        assertEquals(RouteFailure.OFFLINE, state.failure)
        assertTrue(state.canSearch)
        assertFailsWith<IOException> { route.export("Tour", GpxTexts("", "", "")) }
    }

    @Test
    fun `a search can be stopped and another tap starts over`() = runTest(timeout = 60.seconds) {
        val route = OpenRoute(folder / "map.jpg", scanner(FakeWeb { _, _ -> awaitCancellation() }), backgroundScope)
        taps.forEach(route::tap)
        route.state.first { it.canSearch }
        route.search()
        assertNotNull(route.state.value.progress)
        route.stop()
        assertEquals(null to true, route.state.value.run { progress to canSearch })
        route.undo()
        assertEquals(taps.dropLast(1), route.state.first { it.canSearch }.taps)
        repeat(3) { route.undo() }
        assertEquals(RouteState(), route.state.value)
        assertNull(route.state.value.route)
    }

    @Test
    fun `a line that is still being traced when the screen closes is there afterwards`() = runTest(timeout = 60.seconds) {
        val route = OpenRoute(folder / "map.jpg", scanner(FakeWeb { _, _ -> awaitCancellation() }), backgroundScope)
        taps.forEach(route::tap)
        assertTrue(route.state.value.isTracing)
        route.stop()
        assertTrue(route.state.first { !it.isTracing }.canSearch)
    }

    private fun answerTo(address: String): String = when {
        "q=" in address -> names.entries.first { it.key in address }.value.let { truth.toMap(it).toGeo() }
            .let { """[{"lat":"${it.latitude}","lon":"${it.longitude}"},{"lat":"10.5","lon":"20.5"}]""" }
        "interpreter" in address -> line.map { truth.toMap(it).toGeo() }
            .joinToString(",", """{"elements":[{"type":"way","geometry":[""", "]}]}") { """{"lat":${it.latitude},"lon":${it.longitude}}""" }
        else -> "# nothing changed"
    }

    private fun scanner(web: WebClient) = Scanner(folder, folder / "cache", PaintedPhoto().let { UnusedPlatform.create(loader = it, locator = it, web = web) })

    /** Shows the painted map as every photo and reads its names. */
    private inner class PaintedPhoto : PhotoLoader, TextLocator {
        override suspend fun load(source: PhotoSource): Photo = PaintedMap(WIDTH, HEIGHT).line(line).toPixels().toPhoto()

        override suspend fun locate(photo: Photo): PageReading {
            val zoom = photo.width / WIDTH.toDouble()
            val lines = names.map { (name, place) ->
                val (x, y) = Pair((place.x * zoom).roundToInt(), (place.y * zoom).roundToInt())
                TextLine(listOf(Word(name, Box(x - 100, y - 20, x + 100, y + 20))), y, height = 40)
            }
            return PageReading(Box(0, 0, photo.width, (HEIGHT * zoom).roundToInt()), lines.map { listOf(it) }, confidence = 1f)
        }
    }
}
