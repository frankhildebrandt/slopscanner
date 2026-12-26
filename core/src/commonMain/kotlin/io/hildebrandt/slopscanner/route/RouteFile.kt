package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.storage.pageName
import io.hildebrandt.slopscanner.storage.replaceText
import kotlinx.datetime.LocalDate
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

/** A clockwise quarter turn in normalized photo coordinates. */
internal fun Corner.turned() = Corner(1 - y, x)
internal fun MapAnchor.turned() = copy(photo = photo.turned())

@Serializable
private class SavedRoute(
    val taps: Pairs,
    val line: Pairs,
    val offset: Double,
    val parts: List<SavedPart>,
    val anchors: List<SavedAnchor> = emptyList(),
    val checkedOn: String? = null,
)

@Serializable
private class SavedAnchor(val x: Double, val y: Double, val latitude: Double, val longitude: Double)

@Serializable
private class SavedPart(val points: Pairs, val line: Pairs, val isOnTrail: Boolean, val info: TrailInfo = TrailInfo())

/** The route that was found last on the [photo] of a page. It is kept next to the photo, so it is deleted along with the page. */
internal class RouteFile(photo: Path) {
    val file = checkNotNull(photo.parent) / "${photo.pageName}.route.json"

    /** Null if no route has been found yet, or if the file is damaged. */
    fun load(): RouteState? = try {
        read()
    } catch (_: IOException) {
        null
    }

    private fun read(): RouteState? = try {
        file.takeIf(FileSystem.SYSTEM::exists)
            ?.let { Json.decodeFromString<SavedRoute>(FileSystem.SYSTEM.read(it) { readUtf8() }).toState() }
    } catch (_: SerializationException) {
        null
    }

    /** Turns the marks with the photo, keeping the track on earth. A failed write must leave the old page intact. */
    fun turnOnto(photo: Path) {
        val state = read() ?: return
        val route = state.route ?: return
        val parts = route.parts.map { it.copy(line = it.line.map(Corner::turned)) }
        val anchors = state.anchors.map(MapAnchor::turned)
        RouteFile(photo).save(state.taps.map(Corner::turned), state.line.map(Corner::turned), route.copy(parts = parts), anchors)
    }

    /** Replaces the route from before. If the disk is full, that one stays. */
    fun save(taps: List<Corner>, line: List<Corner>, route: FoundRoute, anchors: List<MapAnchor> = emptyList()) {
        val parts = route.parts.map { part ->
            SavedPart(part.points.flatMap { listOf(it.latitude, it.longitude) }, part.line.toPairs(), part.isOnTrail, part.info)
        }
        val landmarks = anchors.map { SavedAnchor(it.photo.x, it.photo.y, it.point.latitude, it.point.longitude) }
        file.replaceText(Json.encodeToString(SavedRoute(taps.toPairs(), line.toPairs(), route.offset, parts, landmarks, route.checkedOn)))
    }
}

private fun SavedRoute.toState(): RouteState? {
    if (!taps.onPhoto(MIN_TAPS) || !line.onPhoto(2) || parts.isEmpty() || !offset.isFinite() || offset < 0) return null
    if (checkedOn != null && LocalDate.Formats.ISO.parseOrNull(checkedOn) == null) return null
    if (anchors.isNotEmpty() && anchors.size !in 2..3) return null
    val landmarks = anchors.map {
        val point = GeoPoint(it.latitude, it.longitude)
        if (it.x !in 0.0..1.0 || it.y !in 0.0..1.0 || !point.isValid) return null
        MapAnchor(Corner(it.x, it.y), point)
    }
    val route = FoundRoute(parts.map { part ->
        // A matched trail can run just outside the picture. Only the original taps and trace must be inside.
        if (part.points.size < 4 || part.points.size % 2 != 0 || part.line.size != part.points.size || !part.line.all { it.isFinite() }) return null
        val points = part.points.chunked(2) { GeoPoint(it[0], it[1]) }
        if (points.any { !it.isValid }) return null
        RoutePart(points, part.line.toCorners(), part.isOnTrail && !part.info.blocked, part.info)
    }, offset, checkedOn)
    if (route.meters <= 0) return null
    return RouteState(taps.toCorners(), line.toCorners(), route = route, anchors = landmarks)
}

private fun Pairs.onPhoto(minimum: Int) = size >= 2 * minimum && size % 2 == 0 && all { it in 0.0..1.0 }

private fun List<Corner>.toPairs(): Pairs = flatMap { listOf(it.x, it.y) }

private fun Pairs.toCorners(): List<Corner> = chunked(2) { Corner(it[0], it[1]) }
