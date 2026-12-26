package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.blankPhoto
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.openPhoto
import io.hildebrandt.slopscanner.page.width
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.recognition.QuartzPhotoLoader
import io.hildebrandt.slopscanner.route.FoundRoute
import io.hildebrandt.slopscanner.route.GeoPoint
import io.hildebrandt.slopscanner.route.RouteFile
import io.hildebrandt.slopscanner.route.RoutePart
import io.hildebrandt.slopscanner.session.Scanner
import io.hildebrandt.slopscanner.session.UnusedPlatform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class TurnedMapTest {
    @Test
    fun `turning a saved map moves all marks and deleting it removes the route`() = runTest {
        val folder = newFolder()
        val app = Scanner(folder, folder / "cache", UnusedPlatform.create(loader = QuartzPhotoLoader()))
        val photo = blankPhoto(200, 100, 0xFFF0EAD6.toInt())
        val scan = app.scans.create(flowOf(NewPage(photo, raw = photo)))
        val original = assertNotNull(app.scans.find(scan)).pages.single().original
        val line = listOf(Corner(0.25, 0.125), Corner(0.5, 0.25), Corner(0.75, 0.875))
        val track = listOf(GeoPoint(46.6, 8.4), GeoPoint(46.61, 8.42))
        val route = FoundRoute(listOf(RoutePart(track, listOf(line.first(), line.last()), true)), 0.7)
        RouteFile(original).save(line, line, route)

        app.pageImporter.turn(scan, original)
        val turned = assertNotNull(app.scans.find(scan)).pages.single().original
        val image = openPhoto(turned)
        assertEquals(100 to 200, image.width to image.height)
        assertFalse(files.exists(RouteFile(original).file))
        val saved = assertNotNull(RouteFile(turned).load())
        assertEquals(line.map { Corner(1 - it.y, it.x) }, saved.taps)
        assertEquals(track, saved.route?.parts?.single()?.points)
        app.scans.deletePage(scan, turned)
        assertFalse(files.exists(RouteFile(turned).file))
    }
}
