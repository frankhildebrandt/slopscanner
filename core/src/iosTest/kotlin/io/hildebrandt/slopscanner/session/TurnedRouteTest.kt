package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.toPhoto
import io.hildebrandt.slopscanner.page.width
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.CodeLocator
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.PhotoSource
import io.hildebrandt.slopscanner.recognition.PlacedCode
import io.hildebrandt.slopscanner.recognition.QuartzPhotoLoader
import io.hildebrandt.slopscanner.recognition.TextLocator
import io.hildebrandt.slopscanner.route.FoundRoute
import io.hildebrandt.slopscanner.route.GeoPoint
import io.hildebrandt.slopscanner.route.MapAnchor
import io.hildebrandt.slopscanner.route.PaintedMap
import io.hildebrandt.slopscanner.route.RouteFile
import io.hildebrandt.slopscanner.route.RoutePart
import io.hildebrandt.slopscanner.route.way
import io.hildebrandt.slopscanner.storage.NewPage
import io.hildebrandt.slopscanner.storage.newFolder
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okio.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TurnedRouteTest {
    private val line = way(20, 60, 150, 130, 280, 50)
    private val taps = line.map { Corner(it.x / 300, it.y / 200) }
    private val track = listOf(GeoPoint(46.6, 8.4), GeoPoint(46.61, 8.42))
    private var beforeLoad: suspend () -> Unit = {}

    @BeforeTest
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun `turning a new map keeps the manual alignment in memory only`() = turnAlignedMap(saved = false)

    @Test
    fun `the draft turns with the trace while the overview keeps the last saved result`() = turnAlignedMap(saved = true)

    private fun turnAlignedMap(saved: Boolean) = runTest {
        val document = openMaps(saved = saved)
        val page = document.state.value.pages.single()
        val route = document.openRoute(page)
        if (saved) {
            route.state.first { it.route != null }
            route.undo()
        } else {
            taps.forEach(route::tap)
        }
        assertTrue(route.state.first { !it.isTracing }.canCalibrate)
        route.beginCalibration()
        route.tap(taps.first())
        route.addAnchor(track.first())
        route.tap(taps.last())
        route.addAnchor(track.last())
        route.applyCalibration()
        val meters = assertNotNull(route.state.value.calibratedMeters)

        document.turnPage(page.original)
        val turned = document.state.first { it.pages.single().original != page.original }.pages.single()
        val draft = document.openRoute(turned).state.first { !it.isTracing }
        val rotated = taps.map { Corner(1 - it.y, it.x) }
        assertEquals(rotated, draft.taps)
        assertEquals(listOf(MapAnchor(rotated.first(), track.first()), MapAnchor(rotated.last(), track.last())), draft.anchors)
        assertTrue(draft.canSearch)
        assertEquals(meters, assertNotNull(draft.calibratedMeters), absoluteTolerance = meters * 0.05)
        assertNull(draft.route)

        document.closeRoute()
        if (saved) {
            val restored = document.openRoute(turned).state.first { it.route != null }
            assertEquals(assertNotNull(turned.route), restored.route)
            assertEquals(rotated, restored.taps)
            assertTrue(restored.anchors.isEmpty())
        } else {
            assertNull(turned.route)
            assertNull(RouteFile(turned.original).load())
            assertTrue(document.openRoute(turned).state.value.taps.isEmpty())
        }
    }

    @Test
    fun `a failed turn keeps the open draft`() = runTest {
        val document = openMaps()
        val page = document.state.value.pages.single()
        val route = document.openRoute(page)
        route.tap(taps.first())
        beforeLoad = { throw IOException("Cannot turn this photo") }
        document.turnPage(page.original)
        document.state.first { it.notice == Notice.IMPORT_FAILED }
        assertSame(route, document.openRoute(page))
        assertEquals(listOf(taps.first()), route.state.value.taps)
    }

    @Test
    fun `turning one map cannot replace a draft opened on another map in the meantime`() = runTest {
        val document = openMaps(count = 2)
        val (first, second) = document.state.value.pages
        document.openRoute(first).tap(taps.first())
        val started = CompletableDeferred<Unit>()
        val resume = CompletableDeferred<Unit>()
        beforeLoad = {
            started.complete(Unit)
            resume.await()
        }
        document.turnPage(first.original)
        started.await()
        val other = document.openRoute(second)
        other.tap(taps.last())
        resume.complete(Unit)
        val pages = document.state.first { it.pages.first().original != first.original }.pages
        assertSame(other, document.openRoute(pages.last()))
        assertEquals(listOf(taps.last()), other.state.value.taps)
        assertTrue(document.openRoute(pages.first()).state.value.taps.isEmpty())
    }

    private suspend fun TestScope.openMaps(count: Int = 1, saved: Boolean = false): OpenDocument {
        val folder = newFolder()
        val loader = object : PhotoLoader {
            override suspend fun load(source: PhotoSource): Photo {
                beforeLoad()
                return QuartzPhotoLoader().load(source)
            }
        }
        val text = object : TextLocator {
            override suspend fun locate(photo: Photo) = PageReading(Box(0, 0, photo.width, photo.height), emptyList(), 1f)
        }
        val codes = object : CodeLocator {
            override suspend fun locate(photo: Photo) = emptyList<PlacedCode>()
        }
        val platform = with(UnusedPlatform) { Platform(loader, text, codes, this, this, this, this, this, this) }
        val app = Scanner(folder, folder / "cache", platform)
        val photo = PaintedMap(300, 200).line(line, thickness = 7.0).toPixels().toPhoto()
        val scan = app.scans.create(flowOf(*Array(count) { NewPage(photo, raw = null) }))
        if (saved) {
            val original = assertNotNull(app.scans.find(scan)).pages.single().original
            val route = FoundRoute(listOf(RoutePart(track, listOf(taps.first(), taps.last()), true)), 0.7)
            RouteFile(original).save(taps, taps, route)
        }
        val document = OpenDocument(scan, app, this)
        document.state.first { it.isIdle }
        app.awaitChanges()
        return document
    }
}
