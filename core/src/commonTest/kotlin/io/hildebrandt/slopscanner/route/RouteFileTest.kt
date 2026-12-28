package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.storage.ScanStore
import io.hildebrandt.slopscanner.storage.Settings
import io.hildebrandt.slopscanner.storage.files
import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.replaceText
import kotlinx.coroutines.test.runTest
import okio.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RouteFileTest {
    private val folder = newFolder()
    private val file = RouteFile(folder / "0001.jpg")
    private val taps = listOf(Corner(0.1, 0.2), Corner(0.5, 0.25), Corner(0.9, 0.3))
    private val places = listOf(GeoPoint(46.6, 8.4), GeoPoint(46.61, 8.42))
    private val route = FoundRoute(listOf(RoutePart(places, taps.take(2), true), RoutePart(places.reversed(), taps.drop(1), false)), 0.7)

    @Test
    fun `a saved route is the same afterwards`() {
        assertNull(file.load())
        file.save(taps, taps, route)
        assertEquals(RouteState(taps, taps, route = route), file.load())
        assertNull(RouteFile(folder / "0002.jpg").load(), "Every page has its own route")
    }

    @Test
    fun `turning a calibrated page rotates just the photo positions and keeps the restrictions and retrieval date`() {
        val info = TrailInfo(TrailDifficulty.ALPINE_HIKING, true, TrailAccess.RESTRICTED, "yes @ (Jun-Sep)")
        val checked = FoundRoute(listOf(route.parts.first().copy(isOnTrail = false, info = info)), 0.15, "2026-04-15")
        val anchors = listOf(MapAnchor(taps.first(), places.first()), MapAnchor(taps.last(), places.last()))
        file.save(taps, taps, checked, anchors)
        val before = assertNotNull(file.load())
        assertEquals(RouteState(taps, taps, route = checked, anchors = anchors), before)
        val turned = folder / "0002.jpg"
        file.turnOnto(turned)
        val after = assertNotNull(RouteFile(turned).load())
        val found = assertNotNull(after.route)
        assertEquals(anchors.map { it.copy(photo = Corner(1 - it.photo.y, it.photo.x)) }, after.anchors)
        assertEquals(checked.checkedOn, found.checkedOn)
        assertEquals(checked.parts.single().points, found.parts.single().points)
        assertEquals(info, found.report.sections.single().info)
        assertEquals(after.taps.first(), found.report.sections.single().start)
        assertEquals(emptyList(), found.gaps)
        assertEquals(false, found.fitsTrails)
    }

    @Test
    fun `the store refuses a late result for a deleted map`() = runTest {
        val store = ScanStore(folder, Settings(folder / "settings.properties"))
        val scan = (folder / "1700000000000").also(files::createDirectory)
        val photo = scan / "0001.jpg"
        val state = RouteState(taps, taps, route = route)
        photo.replaceText("map")
        store.saveRoute(photo, state)
        assertEquals(state, store.loadRoute(photo))
        store.deletePage(scan.name, photo)
        assertFailsWith<IOException> { store.saveRoute(photo, state) }
        assertNull(store.loadRoute(photo))
    }

    @Test
    fun `a damaged file is like none`() {
        (folder / "0001.route.json").replaceText("{\"taps\":[0.1")
        assertNull(file.load())
    }

    @Test
    fun `valid JSON with damaged coordinates cannot prevent a scan from opening`() {
        val pair = "[0.1,0.2,0.4,0.6]"
        val taps = "[0.1,0.2,0.4,0.6,0.7,0.8]"
        val part = """{"points":[46.6,8.4,46.61,8.42],"line":$pair,"isOnTrail":true}"""
        val valid = """{"taps":$taps,"line":$pair,"offset":0.1,"parts":[$part]}"""
        file.file.replaceText(valid)
        val old = assertNotNull(file.load())
        assertEquals(emptyList(), old.anchors)
        assertNull(old.route?.checkedOn)
        assertEquals(TrailInfo(), old.route?.parts?.first()?.info)
        val anchor = """{"x":0.1,"y":0.2,"latitude":46.5,"longitude":8.4}"""
        val damaged = listOf(
            valid.dropLast(1) + ""","anchors":[$anchor]}""",
            valid.dropLast(1) + ""","anchors":[$anchor,$anchor]}""".replaceFirst("46.5", "146.5"),
            valid.dropLast(1) + ""","checkedOn":"2026-02-31"}""",
            valid.replace(taps, "[0.1,0.2,0.4,0.6,0.7]"),
            valid.replace(taps, "[0.1,0.2,0.4,0.6,0.7,1.1]"),
            valid.replaceFirst(pair, "[0.1,0.2,0.4]"),
            valid.replace(part, ""),
            valid.replace("46.6,8.4,46.61,8.42", ""),
            valid.replace("46.6,8.4,46.61,8.42", "46.6,8.4,46.61"),
            valid.replace("46.61,8.42", "46.6,8.4"),
            valid.replace("46.61", "146.61"),
            valid.replace(part, part.replace(pair, "[0.1,0.2]")),
            valid.replace("offset\":0.1", "offset\":-1"),
        )
        for (text in damaged) {
            file.file.replaceText(text)
            assertNull(file.load(), text)
        }
    }

    @Test
    fun `a turn keeps the track and turns all marks on the page`() {
        file.save(taps, taps, route)
        val turned = folder / "0002.jpg"
        file.turnOnto(turned)
        val state = assertNotNull(RouteFile(turned).load())
        val expected = taps.map { Corner(1 - it.y, it.x) }
        assertEquals(expected, state.taps)
        assertEquals(expected, state.line)
        val parts = listOf(route.parts[0].copy(line = expected.take(2)), route.parts[1].copy(line = expected.drop(1)))
        assertEquals(route.copy(parts = parts), state.route)
        val texts = GpxTexts("Tour", "Check", "Gap", testTrailLabels)
        assertEquals(route.toGpx(texts), assertNotNull(state.route).toGpx(texts))
    }

    @Test
    fun `a failed update leaves the last route available`() {
        file.save(taps, taps, route)
        files.createDirectory(folder / "0001.route.json.new")
        assertFailsWith<IOException> { file.save(taps, taps, route.copy(offset = 2.0)) }
        assertEquals(route, file.load()?.route)
    }
}
