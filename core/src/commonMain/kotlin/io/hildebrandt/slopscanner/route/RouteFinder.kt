package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.recognition.TextLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.IOException

/** What is being done to find a route. */
enum class RouteStep { READING, PLACES, TRAILS, MATCHING }

/** While places are looked up, [done] tells how many of the names on the map have been asked for. */
data class RouteProgress(val step: RouteStep, val done: Int = 0, val total: Int = 0)

/** What a source of data can lack. Another map or the services may still know it. */
private val MISSES = setOf(RouteFailure.NOT_FOUND, RouteFailure.NO_TRAILS)

/** The drawn [line], and what tells where it is on earth: the names on the map or, after a manual calibration, its [position]. */
private class Query(val line: TracedLine, val labels: List<MapLabel>, val position: Similarity?)

/**
 * The region comes from names on the map or from manual calibration. Only the automatic search needs names. Both can look
 * into the [maps] on the device, which sends nothing, or ask services. The services get the names and the rounded area
 * around the line, and all searches there share one daily [limit].
 */
internal class RouteFinder(
    private val textLocator: TextLocator,
    private val web: WebClient,
    private val places: NominatimSearch,
    private val limit: DailyLimit,
    private val maps: OfflineMaps,
) {
    /** Two documents must not both spend the last search of the day. */
    private val searches = Mutex()

    /** The [line] was traced on a copy of the [photo] that is [photoScale] times smaller. */
    suspend fun find(photo: Photo, line: TracedLine, photoScale: Double, inMaps: Boolean, show: (RouteProgress) -> Unit): FoundRoute =
        search(line, inMaps, show) {
            show(RouteProgress(RouteStep.READING))
            val labels = withContext(Dispatchers.Default) { textLocator.readLabels(photo, line.points, photoScale) }
            if (labels.size < MIN_NAMES) throw RouteException(RouteFailure.NO_NAMES)
            Query(line, labels, position = null)
        }

    /** No second photo load, OCR or place lookup, even if no trails are found. */
    suspend fun findCalibrated(line: TracedLine, position: Similarity, inMaps: Boolean, show: (RouteProgress) -> Unit): FoundRoute =
        search(line, inMaps, show) { Query(line, emptyList(), position) }

    private suspend fun search(line: TracedLine, inMaps: Boolean, show: (RouteProgress) -> Unit, read: suspend () -> Query): FoundRoute =
        searches.withLock {
            if (!inMaps && withContext(Dispatchers.IO) { limit.isReached }) throw RouteException(RouteFailure.LIMIT_REACHED)
            if (line.points.length() == 0.0) throw RouteException(RouteFailure.NO_TRAILS)
            val query = read()
            if (inMaps) searchMaps(query, show) else searchOnline(query, show)
        }

    /** Takes the first map in which the route is on known trails, or else the best one. A damaged map knows nothing. */
    private suspend fun searchMaps(query: Query, show: (RouteProgress) -> Unit): FoundRoute {
        val routes = mutableListOf<FoundRoute>()
        for (map in maps.open()) {
            try {
                routes += map.findRoute(query, show)
            } catch (e: RouteException) {
                if (e.failure !in MISSES) throw e
            } catch (_: IOException) {
                continue
            }
            if (routes.lastOrNull()?.geometryMatches == true) break
        }
        return routes.minByOrNull { it.misfit } ?: throw RouteException(RouteFailure.NOT_IN_MAPS)
    }

    private suspend fun searchOnline(query: Query, show: (RouteProgress) -> Unit): FoundRoute = try {
        OnlineSource(CountedWebClient(web, limit), web.findAddresses(), places).findRoute(query, show)
    } catch (_: IOException) {
        throw RouteException(RouteFailure.OFFLINE)
    }
}

private suspend fun RouteSource.findRoute(query: Query, show: (RouteProgress) -> Unit): FoundRoute {
    val position = query.position ?: locateMap(query.labels, show)
    show(RouteProgress(RouteStep.TRAILS))
    val trails = withContext(Dispatchers.IO) { findTrails(areaAround(query.line.points, position)) }
    val day = date
    show(RouteProgress(RouteStep.MATCHING))
    return withContext(Dispatchers.Default) {
        val route = if (query.position == null) matchTrails(query.line, position, trails) else matchCalibrated(query.line, position, trails)
        route?.copy(checkedOn = day) ?: throw RouteException(RouteFailure.NO_TRAILS)
    }
}

private suspend fun RouteSource.locateMap(labels: List<MapLabel>, show: (RouteProgress) -> Unit): Similarity {
    val names = labels.mapIndexed { index, label ->
        show(RouteProgress(RouteStep.PLACES, index, labels.size))
        NamedPlaces(label, findPlaces(label.name))
    }
    return withContext(Dispatchers.Default) { locate(names, size) } ?: throw RouteException(RouteFailure.NOT_FOUND)
}
