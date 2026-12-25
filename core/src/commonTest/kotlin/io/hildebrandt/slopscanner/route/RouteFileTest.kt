package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.replaceText
import kotlin.test.Test
import kotlin.test.assertEquals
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
    fun `a damaged file is like none`() {
        (folder / "0001.route.json").replaceText("{\"taps\":[0.1")
        assertNull(file.load())
    }
}
