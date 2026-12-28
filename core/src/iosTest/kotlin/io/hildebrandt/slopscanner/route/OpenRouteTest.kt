package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.document.today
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
import io.hildebrandt.slopscanner.storage.writeText
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.SYSTEM

private const val WIDTH = 1000
private const val HEIGHT = 800

@OptIn(ExperimentalCoroutinesApi::class)
class OpenRouteTest {
    private val folder = newFolder()
    private val searches = folder / "route-searches.properties"
    private val origin = GeoPoint(46.6, 8.4).toMap()
    private val truth = Similarity(10 / origin.groundScale, 0.0, origin)
    private val line = List(80) { Corner(100.0 + 10 * it, 400 + 120 * sin(it / 9.0) + 30 * sin(it / 3.1)) }
    private val taps = listOf(line.first(), line[30], line[55], line.last()).map { Corner(it.x / WIDTH, it.y / HEIGHT) }
    private val names = mapOf("Realp" to Corner(150.0, 150.0), "Airolo" to Corner(850.0, 200.0), "Oberwald" to Corner(200.0, 700.0), "Hospental" to Corner(800.0, 650.0))

    @BeforeTest
    fun setUp() {
        (folder / "map.jpg").writeText("painted map")
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun `a tapped route is found on earth and written to a file`() = runTest(timeout = 60.seconds) {
        val web = FakeWeb { address, _ -> WebAnswer(200, answerTo(address)) }
        val reported = mutableListOf<FoundRoute>()
        val route = OpenRoute(folder / "map.jpg", scanner(web), backgroundScope, reported::add)
        taps.take(2).forEach(route::tap)
        assertEquals(true to emptyList(), route.state.value.run { needsTaps to line })
        taps.drop(2).forEach(route::tap)
        val traced = route.state.first { it.canSearch }
        assertTrue(traced.line.map { Corner(it.x * WIDTH, it.y * HEIGHT) }.distanceTo(line) < 6)
        assertEquals(emptyList(), web.requests, "Nothing is sent before the search")

        route.search()
        val found = assertNotNull(route.state.first { !it.isSaving && (it.route != null || it.failure != null) }.route)
        assertTrue(found.fitsTrails)
        assertEquals(today().toString(), found.checkedOn)
        assertTrue(found.parts.flatMap { it.line }.map { Corner(it.x * WIDTH, it.y * HEIGHT) }.distanceTo(line) < 6)
        assertEquals(1 + names.size + 1, web.requests.size)
        assertEquals(listOf(found), reported)
        assertContains(searches.readText(), "count=1")

        val file = route.export("Tour", GpxTexts("Tour", "Careful", "Gap", testTrailLabels))
        assertEquals("Tour.gpx", file.name)
        assertContains(file.readText(), "<trkpt lat=\"46.")

        route.tap(taps.first())
        assertNotNull(route.state.value.route)
        route.undo()
        assertEquals(null to taps, route.state.value.run { this.route to this.taps })
        assertTrue(route.state.value.canSearch)
    }

    @Test
    fun `a found route is there again without a search`() = runTest(timeout = 60.seconds) {
        val first = OpenRoute(folder / "map.jpg", scanner(FakeWeb { address, _ -> WebAnswer(200, answerTo(address)) }), backgroundScope)
        taps.forEach(first::tap)
        first.state.first { it.canSearch }
        first.search()
        val found = first.state.first { it.route != null && !it.isSaving }

        val web = FakeWeb { _, _ -> throw IOException("offline") }
        val again = OpenRoute(folder / "map.jpg", scanner(web), backgroundScope)
        assertEquals(found, again.state.first { it.route != null })
        assertContains(again.export("Tour", GpxTexts("Tour", "Careful", "Gap", testTrailLabels)).readText(), "<trkpt lat=\"46.")
        assertEquals(emptyList(), web.requests)

        again.undo()
        assertEquals(found.line to taps, again.state.first { it.canSearch }.run { line to this.taps })
    }

    @Test
    fun `early taps while saving cannot hide a route when reopening the map`() = runTest(timeout = 60.seconds) {
        val web = FakeWeb { address, _ -> WebAnswer(200, answerTo(address)) }
        val app = scanner(web)
        val file = folder / "map.jpg"
        val first = OpenRoute(file, app, backgroundScope)
        taps.forEach(first::tap)
        first.state.first { it.canSearch }

        // Hold up the next write with an import, as can happen while another document is being saved.
        val writing = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        launch {
            app.scans.addPages("1700000000000", flow {
                writing.complete(Unit)
                release.await()
            }, emptyList())
        }
        writing.await()
        first.search()
        val result = first.state.first { it.isSaving }
        assertFalse(result.canSearch)
        assertFalse(result.canUndo)
        first.stop()
        first.close()
        val again = OpenRoute(file, app, backgroundScope)
        taps.reversed().forEach(again::tap)

        val other = (folder / "other.jpg").apply { writeText("another painted map") }
        val fresh = OpenRoute(other, app, backgroundScope)
        taps.forEach(fresh::tap)
        assertEquals(taps, fresh.state.value.taps)
        release.complete(Unit)
        assertEquals(result.copy(isSaving = false), again.state.first { it.route != null || it.canSearch })
        assertEquals(taps, fresh.state.first { it.canSearch }.taps)
    }

    @Test
    fun `a photo that fails to load can be retried locally without losing the taps`() = runTest(timeout = 60.seconds) {
        val web = FakeWeb { _, _ -> error("Nothing should be sent") }
        val photo = PaintedPhoto().apply { beforeLoad = { throw IOException("damaged photo") } }
        val route = OpenRoute(folder / "map.jpg", scanner(web, photo), backgroundScope)
        taps.forEach(route::tap)
        val failed = route.state.first { it.failure != null }
        assertEquals(RouteFailure.READ_FAILED, failed.failure)
        assertFalse(failed.isTracing)
        assertTrue(failed.canRetryTracing)
        assertFalse(failed.canSearch)

        photo.beforeLoad = {}
        route.retryTracing()
        val traced = route.state.first { it.canSearch }
        assertEquals(taps, traced.taps)
        assertNull(traced.failure)
        assertEquals(emptyList(), web.requests)
    }

    @Test
    fun `photo and recognition failures during a search keep the line and do not look like network errors`() = runTest(timeout = 60.seconds) {
        val web = FakeWeb { _, _ -> error("Nothing should be sent") }
        val photo = PaintedPhoto()
        val route = OpenRoute(folder / "map.jpg", scanner(web, photo), backgroundScope)
        taps.forEach(route::tap)
        val traced = route.state.first { it.canSearch }

        suspend fun checkFailure() {
            route.search()
            val failed = route.state.first { it.failure != null }
            assertEquals(traced.copy(failure = RouteFailure.READ_FAILED), failed)
            assertTrue(failed.canSearch)
            assertFalse(failed.canRetryTracing)
        }

        photo.beforeLoad = { throw IOException("photo unavailable") }
        checkFailure()
        photo.beforeLoad = {}
        photo.readFailure = IOException("local service unavailable")
        checkFailure()
        photo.readFailure = IllegalStateException("recognizer unavailable")
        checkFailure()
        assertEquals(emptyList(), web.requests)
    }

    @Test
    fun `fewer than three readable names never leave the device`() = runTest(timeout = 60.seconds) {
        val web = FakeWeb { _, _ -> error("Nothing should be sent") }
        val route = OpenRoute(folder / "map.jpg", scanner(web, PaintedPhoto(nameCount = 2)), backgroundScope)
        taps.forEach(route::tap)
        route.state.first { it.canSearch }
        route.search()
        assertEquals(RouteFailure.NO_NAMES, route.state.first { it.failure != null }.failure)
        assertEquals(emptyList(), web.requests)
        assertFalse(FileSystem.SYSTEM.exists(searches))
    }

    @Test
    fun `a rotated map with no names can be aligned locally and reopened with its restrictions`() = runTest(timeout = 60.seconds) {
        val turned = Similarity(0.0, truth.scale, origin)
        val landmarks = names.values.take(3).map { place ->
            MapAnchor(Corner(place.x / WIDTH, place.y / HEIGHT), turned.toMap(place).toGeo())
        }
        val bodies = mutableListOf<String>()
        val web = FakeWeb { address, body ->
            check("q=" !in address)
            if (body != null) bodies += body
            val tags = """{"highway":"via_ferrata","sac_scale":"alpine_hiking","foot":"no"}"""
            val geometry = line.map { turned.toMap(it).toGeo() }.joinToString(",") { """{"lat":${it.latitude},"lon":${it.longitude}}""" }
            val data = """{"elements":[{"type":"way","tags":$tags,"geometry":[$geometry]}]}"""
            WebAnswer(200, if ("interpreter" in address) data else "# default")
        }
        val photo = PaintedPhoto(nameCount = 0)
        val app = scanner(web, photo)
        val route = OpenRoute(folder / "map.jpg", app, backgroundScope)
        route.beginCalibration()
        assertNull(route.state.value.calibration)
        taps.forEach(route::tap)
        val traced = route.state.first { it.canSearch }
        route.search()
        val failed = route.state.first { it.failure != null }
        assertEquals(RouteFailure.NO_NAMES, failed.failure)
        assertTrue(failed.canCalibrate)
        photo.beforeLoad = { throw IOException("The manual search already has a trace") }
        photo.readFailure = IOException("OCR must not run again")
        route.beginCalibration()
        for (landmark in landmarks) {
            route.tap(landmark.photo)
            assertEquals(landmark.photo, route.state.value.calibration?.pending)
            route.addAnchor(landmark.point)
        }
        assertEquals(true, route.state.value.calibration?.canApply)
        assertFalse(route.state.value.canSearch)
        route.search()
        assertNull(route.state.value.progress)
        route.applyCalibration()
        val aligned = route.state.value
        assertNull(aligned.calibration)
        assertNull(aligned.failure)
        assertTrue(aligned.canSearch)
        assertEquals(landmarks, aligned.anchors)
        assertEquals(traced.line, aligned.line)
        assertEquals(traced.taps, aligned.taps)
        val length = line.map(turned::toMap).groundLength()
        assertEquals(length, assertNotNull(aligned.calibratedMeters), length * 0.1)
        assertEquals(emptyList(), web.requests)
        route.search()
        val result = route.state.first { !it.isSaving && (it.route != null || it.failure != null) }
        val found = assertNotNull(result.route, result.failure?.name)
        assertEquals(today().toString(), found.checkedOn)
        assertEquals(TrailDifficulty.ALPINE_HIKING, found.report.highestDifficulty)
        assertTrue(found.report.hasViaFerrata && found.report.hasBlocked)
        assertEquals(TrailAccess.CLOSED, found.report.sections.single().info.access)
        assertTrue(found.gaps.isEmpty())
        // The shortest trace can follow the edge of this five-pixel stroke. Do not shift the calibrated photo
        // just to make the confidence threshold: the track itself must still match the path on earth.
        assertTrue(found.offset < 3.0)
        assertEquals(length, found.meters, length * 0.02)
        assertTrue(found.parts.flatMap { it.line }.map { Corner(it.x * WIDTH, it.y * HEIGHT) }.distanceTo(line) < 1)
        assertFalse(found.fitsTrails)
        assertEquals(2, web.requests.size, "Only service addresses and a rounded Overpass area")
        val query = bodies.single()
        assertContains(query, "out body geom".urlEncoded())
        for (anchor in landmarks) assertFalse(anchor.point.latitude.toString().urlEncoded() in query)
        assertContains(searches.readText(), "count=1")

        val again = OpenRoute(folder / "map.jpg", app, backgroundScope)
        assertEquals(result, again.state.first { it.route != null })
        assertEquals(2, web.requests.size)
        photo.beforeLoad = {}
        again.undo()
        val editing = again.state.first { it.canCalibrate }
        assertEquals(landmarks, editing.anchors)
        assertEquals(aligned.calibratedMeters, editing.calibratedMeters)
        again.clearCalibration()
        assertTrue(again.state.value.anchors.isEmpty())
        assertNull(again.state.value.calibratedMeters)
        assertEquals(2, web.requests.size)
    }

    @Test
    fun `editing landmarks cannot consume route taps or replace a valid alignment on cancellation`() = runTest(timeout = 60.seconds) {
        val web = FakeWeb { _, _ -> error("Nothing should be sent") }
        val route = OpenRoute(folder / "map.jpg", scanner(web), backgroundScope)
        taps.forEach(route::tap)
        val traced = route.state.first { it.canCalibrate }
        route.beginCalibration()
        route.undo()
        assertFalse(route.state.value.canUndo)
        route.tap(taps.first())
        route.addAnchor(GeoPoint(91.0, 0.0))
        route.tap(taps.last())
        assertEquals(taps.first(), route.state.value.calibration?.pending)
        route.cancelAnchor()
        assertNull(route.state.value.calibration?.pending)
        route.cancelCalibration()
        assertEquals(traced, route.state.value)

        route.beginCalibration()
        route.tap(taps.first())
        route.addAnchor(truth.toMap(line.first()).toGeo())
        route.tap(taps.first())
        route.addAnchor(truth.toMap(line.last()).toGeo())
        route.applyCalibration()
        assertEquals(CalibrationIssue.TOO_CLOSE, route.state.value.calibration?.issue)
        route.undo()
        route.tap(taps.last())
        route.addAnchor(truth.toMap(line.last()).toGeo())
        route.applyCalibration()
        val aligned = route.state.value
        assertEquals(2, aligned.anchors.size)
        route.beginCalibration()
        route.editAnchor(0)
        val editing = assertNotNull(route.state.value.calibration)
        assertEquals(1, editing.pendingNumber)
        assertEquals(aligned.anchors[0], editing.editing)
        assertFalse(editing.canApply)
        route.cancelAnchor()
        assertEquals(aligned.anchors, route.state.value.calibration?.anchors)
        route.editAnchor(0)
        route.addAnchor(GeoPoint(46.601, 8.401))
        val changed = assertNotNull(route.state.value.calibration)
        assertEquals(taps.first(), changed.anchors.first().photo)
        assertEquals(GeoPoint(46.601, 8.401), changed.anchors.first().point)
        assertEquals(aligned.anchors.last(), changed.anchors.last())
        route.editAnchor(0)
        route.removeAnchor()
        assertEquals(aligned.anchors.drop(1), route.state.value.calibration?.anchors)
        assertEquals(CalibrationIssue.TOO_FEW, route.state.value.calibration?.issue)
        route.cancelCalibration()
        assertEquals(aligned, route.state.value)

        route.beginCalibration()
        route.tap(taps[1])
        route.addAnchor(GeoPoint(12.0, 22.0))
        assertEquals(CalibrationIssue.INCONSISTENT, route.state.value.calibration?.issue)
        assertFalse(route.state.value.calibration!!.canApply)
        route.tap(taps[2])
        assertNull(route.state.value.calibration?.pending)
        route.cancelCalibration()
        assertEquals(aligned, route.state.value)
        route.undo()
        val shorter = route.state.first { it.canSearch }
        assertEquals(taps.dropLast(1), shorter.taps)
        assertEquals(aligned.anchors, shorter.anchors)
        assertTrue(assertNotNull(shorter.calibratedMeters) < assertNotNull(aligned.calibratedMeters))
        assertEquals(emptyList(), web.requests)
    }

    @Test
    fun `a late failure from a stopped search cannot replace a new trace`() = runTest(timeout = 60.seconds) {
        val photo = PaintedPhoto()
        val route = OpenRoute(folder / "map.jpg", scanner(FakeWeb { _, _ -> error("Nothing should be sent") }, photo), backgroundScope)
        taps.forEach(route::tap)
        route.state.first { it.canSearch }
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        photo.beforeLoad = {
            started.complete(Unit)
            withContext(NonCancellable) { release.await() }
            throw IOException("cancelled by the platform")
        }
        route.search()
        started.await()
        val oldSearch = backgroundScope.coroutineContext.job.children.toList()
        route.stop()
        route.undo()
        val changed = route.state.first { it.canSearch }
        assertEquals(taps.dropLast(1), changed.taps)
        release.complete(Unit)
        oldSearch.joinAll()
        assertEquals(changed, route.state.value)
    }

    @Test
    fun `a route that cannot be saved is still available to share`() = runTest(timeout = 60.seconds) {
        val web = FakeWeb { address, _ -> WebAnswer(200, answerTo(address)) }
        val reported = mutableListOf<FoundRoute>()
        val route = OpenRoute(folder / "map.jpg", scanner(web), backgroundScope, reported::add)
        FileSystem.SYSTEM.createDirectories(folder / "map.route.json.new")
        taps.forEach(route::tap)
        route.state.first { it.canSearch }
        route.search()
        val result = route.state.first { it.failure != null }
        assertEquals(RouteFailure.NOT_SAVED, result.failure)
        assertNotNull(result.route)
        assertTrue(result.canUndo)
        assertEquals(emptyList(), reported, "The overview should only list saved routes")
        assertContains(route.export("Tour", GpxTexts("Tour", "Careful", "Gap", testTrailLabels)).readText(), "<trkpt lat=\"46.")
        route.undo()
        assertNull(route.state.value.failure)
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
        assertFailsWith<IOException> { route.export("Tour", GpxTexts("", "", "", testTrailLabels)) }
        assertFalse(FileSystem.SYSTEM.exists(searches), "Nobody has answered, so the search does not count")
    }

    @Test
    fun `a search with known names counts once the trails are answered`() = runTest(timeout = 60.seconds) {
        var isOnline = true
        val web = FakeWeb { address, _ -> if (isOnline) WebAnswer(200, answerTo(address)) else throw IOException("offline") }
        val route = OpenRoute(folder / "map.jpg", scanner(web), backgroundScope)
        taps.forEach(route::tap)
        route.state.first { it.canSearch }
        route.search()
        route.state.first { it.route != null && !it.isSaving }
        assertContains(searches.readText(), "count=1")

        isOnline = false
        route.search()
        assertEquals(RouteFailure.OFFLINE, route.state.first { it.failure != null }.failure)
        assertContains(searches.readText(), "count=1")

        isOnline = true
        web.requests.clear()
        route.search()
        route.state.first { it.route != null && !it.isSaving }
        assertEquals(2, web.requests.size, "Only the addresses and the trails are asked for")
        assertContains(searches.readText(), "count=2")
    }

    @Test
    fun `after the last search of the day nothing is sent`() = runTest(timeout = 60.seconds) {
        repeat(SEARCHES_PER_DAY) { DailyLimit(searches).add() }
        val web = FakeWeb { address, _ -> WebAnswer(200, answerTo(address)) }
        val route = OpenRoute(folder / "map.jpg", scanner(web), backgroundScope)
        taps.forEach(route::tap)
        route.state.first { it.canSearch }
        route.search()
        assertEquals(RouteFailure.LIMIT_REACHED, route.state.first { it.failure != null }.failure)
        assertEquals(emptyList(), web.requests)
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

    @Test
    fun `a map on the device is searched first and nothing is sent`() = runTest(timeout = 60.seconds) {
        repeat(SEARCHES_PER_DAY) { DailyLimit(searches).add() }
        saveMap("austria", GeoPoint(47.0, 15.0).toMap(), names = mapOf("Graz" to GeoPoint(47.0, 15.4)))
        saveMap("switzerland", origin)
        val web = FakeWeb { _, _ -> error("Nothing should be sent") }
        val route = OpenRoute(folder / "map.jpg", scanner(web), backgroundScope)
        taps.forEach(route::tap)
        assertTrue(route.state.first { it.canSearch }.usesMaps)
        route.search()
        val state = route.state.first { !it.isSaving && (it.route != null || it.failure != null) }
        val found = assertNotNull(state.route, state.failure?.name)
        assertTrue(found.geometryMatches)
        assertEquals("2026-12-27", found.checkedOn)
        assertEquals(TrailAccess.CLOSED, found.report.access)
        assertEquals(emptyList(), web.requests)
        route.undo()
        assertFalse(route.state.value.usesMaps, "The services may know it better")
    }

    @Test
    fun `an aligned photo needs no names to be found in a map on the device`() = runTest(timeout = 60.seconds) {
        saveMap("switzerland", origin)
        val route = OpenRoute(folder / "map.jpg", scanner(FakeWeb { _, _ -> error("Nothing should be sent") }, PaintedPhoto(nameCount = 0)), backgroundScope)
        taps.forEach(route::tap)
        route.state.first { it.canSearch }
        route.search()
        assertEquals(RouteFailure.NO_NAMES, route.state.first { it.failure != null }.failure)
        route.beginCalibration()
        for (place in names.values.take(2)) {
            route.tap(Corner(place.x / WIDTH, place.y / HEIGHT))
            route.addAnchor(truth.toMap(place).toGeo())
        }
        route.applyCalibration()
        assertTrue(route.state.value.usesMaps)
        route.search()
        val found = assertNotNull(route.state.first { it.route != null || it.failure != null }.route)
        assertTrue(found.gaps.isEmpty() && found.offset < 3.0)
    }

    @Test
    fun `a route that is in no map on the device can be searched for online`() = runTest(timeout = 60.seconds) {
        saveMap("austria", GeoPoint(47.0, 15.0).toMap(), names = mapOf("Graz" to GeoPoint(47.0, 15.4)))
        (folder / "maps" / "bremen.zip").writeText("damaged")
        val web = FakeWeb { address, _ -> WebAnswer(200, answerTo(address)) }
        val route = OpenRoute(folder / "map.jpg", scanner(web), backgroundScope)
        taps.forEach(route::tap)
        route.state.first { it.canSearch }
        route.search()
        val missed = route.state.first { it.failure != null }
        assertEquals(RouteFailure.NOT_IN_MAPS to false, missed.run { failure to usesMaps })
        assertEquals(emptyList(), web.requests)
        route.search()
        assertEquals(today().toString(), assertNotNull(route.state.first { it.route != null }.route).checkedOn)
    }

    /** Saves a map with the names and the line of the photo, moved to another [place], where walking is not allowed. */
    private fun saveMap(area: String, place: Corner, names: Map<String, GeoPoint>? = null) {
        val there = Similarity(10 / place.groundScale, 0.0, place)
        writePackage(
            folder / "maps" / "$area.zip",
            names ?: this.names.mapValues { (_, pixel) -> there.toMap(pixel).toGeo() },
            line.map { there.toMap(it).toGeo().toJoint() }.zipWithNext { from, to -> PackedTrail(listOf(from.joined(), to.joined()), rule = 1) },
            rules = listOf("{}", """{"foot":"no"}"""),
        )
    }

    private fun Joint.joined() = Joint(x, y, isJoined = true)

    private fun answerTo(address: String): String = when {
        "q=" in address -> names.entries.first { it.key in address }.value.let { truth.toMap(it).toGeo() }
            .let { """[{"lat":"${it.latitude}","lon":"${it.longitude}"},{"lat":"10.5","lon":"20.5"}]""" }
        "interpreter" in address -> line.map { truth.toMap(it).toGeo() }
            .joinToString(",", """{"elements":[{"type":"way","geometry":[""", "]}]}") { """{"lat":${it.latitude},"lon":${it.longitude}}""" }
        else -> "# nothing changed"
    }

    private fun scanner(web: WebClient, photo: PaintedPhoto = PaintedPhoto()) =
        Scanner(folder, folder / "cache", UnusedPlatform.create(loader = photo, locator = photo, web = web))

    /** Shows the painted map as every photo and reads its names. */
    private inner class PaintedPhoto(private val nameCount: Int = names.size) : PhotoLoader, TextLocator {
        var beforeLoad: suspend () -> Unit = {}
        var readFailure: Exception? = null

        override suspend fun load(source: PhotoSource): Photo {
            beforeLoad()
            return PaintedMap(WIDTH, HEIGHT).line(line).toPixels().toPhoto()
        }

        override suspend fun locate(photo: Photo): PageReading {
            readFailure?.let { throw it }
            val zoom = photo.width / WIDTH.toDouble()
            val lines = names.entries.take(nameCount).map { (name, place) ->
                val (x, y) = Pair((place.x * zoom).roundToInt(), (place.y * zoom).roundToInt())
                TextLine(listOf(Word(name, Box(x - 100, y - 20, x + 100, y + 20))), y, height = 40)
            }
            return PageReading(Box(0, 0, photo.width, (HEIGHT * zoom).roundToInt()), lines.map { listOf(it) }, confidence = 1f)
        }
    }
}
