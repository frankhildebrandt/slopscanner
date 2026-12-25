package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.storage.pageName
import io.hildebrandt.slopscanner.storage.replaceText
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.SYSTEM

/** Pairs of numbers: x and y, or latitude and longitude, in turn. */
private typealias Pairs = List<Double>

@Serializable
private class SavedRoute(val taps: Pairs, val line: Pairs, val offset: Double, val parts: List<SavedPart>)

@Serializable
private class SavedPart(val points: Pairs, val line: Pairs, val isOnTrail: Boolean)

/** The route that was found last on the [photo] of a page. It is kept next to the photo, so it is deleted along with the page. */
internal class RouteFile(photo: Path) {
    private val file = checkNotNull(photo.parent) / "${photo.pageName}.route.json"

    /** Null if no route has been found yet, or if the file is damaged. */
    fun load(): RouteState? = try {
        file.takeIf(FileSystem.SYSTEM::exists)
            ?.let { Json.decodeFromString<SavedRoute>(FileSystem.SYSTEM.read(it) { readUtf8() }).toState() }
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        null
    }

    /** Replaces the route from before. If the disk is full, that one stays. */
    fun save(taps: List<Corner>, line: List<Corner>, route: FoundRoute) {
        val parts = route.parts.map { part ->
            SavedPart(part.points.flatMap { listOf(it.latitude, it.longitude) }, part.line.toPairs(), part.isOnTrail)
        }
        try {
            file.replaceText(Json.encodeToString(SavedRoute(taps.toPairs(), line.toPairs(), route.offset, parts)))
        } catch (_: IOException) {
        }
    }
}

private fun SavedRoute.toState(): RouteState {
    val parts = parts.map { part -> RoutePart(part.points.chunked(2) { GeoPoint(it[0], it[1]) }, part.line.toCorners(), part.isOnTrail) }
    return RouteState(taps.toCorners(), line.toCorners(), route = FoundRoute(parts, offset))
}

private fun List<Corner>.toPairs(): Pairs = flatMap { listOf(it.x, it.y) }

private fun Pairs.toCorners(): List<Corner> = chunked(2) { Corner(it[0], it[1]) }
