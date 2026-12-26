package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.recognition.TextLocator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.IOException
import okio.Path
import kotlin.time.Duration.Companion.milliseconds

/** More names take longer and hardly make the result better. */
private const val MAX_NAMES = 20

/** Nominatim allows one request per second. */
internal val SEARCH_PAUSE = 1_100.milliseconds

/** What is being done to find a route. */
enum class RouteStep { READING, PLACES, TRAILS, MATCHING }

/** While places are looked up, [done] tells how many of the names on the map have been asked for. */
data class RouteProgress(val step: RouteStep, val done: Int = 0, val total: Int = 0)

/**
 * Finds out where on earth a line on a map is. The names on the map tell the region, and the trails there tell the exact
 * course. Only names and the area around the line are sent, never the photo. The [limit] tells whether
 * another search is allowed today.
 */
internal class RouteFinder(
    private val textLocator: TextLocator,
    private val web: WebClient,
    answers: Path,
    private val limit: DailyLimit,
) {
    private val cache = AnswerCache(answers)
    private val pace = Pace(SEARCH_PAUSE)

    /** The [line] was traced on a copy of the [photo] that is [photoScale] times smaller. */
    suspend fun find(photo: Photo, line: TracedLine, photoScale: Double, show: (RouteProgress) -> Unit): FoundRoute = try {
        if (limit.isReached) throw RouteException(RouteFailure.LIMIT_REACHED)
        show(RouteProgress(RouteStep.READING))
        val labels = withContext(Dispatchers.Default) { textLocator.readLabels(photo, line.points, photoScale) }
        if (labels.isEmpty()) throw RouteException(RouteFailure.NO_NAMES)
        val addresses = web.findAddresses()
        val services = CountedWebClient(web, limit)
        val names = findPlaces(labels, NominatimSearch(services, addresses.places, cache, pace), show)
        val position = withContext(Dispatchers.Default) { locate(names) } ?: throw RouteException(RouteFailure.NOT_FOUND)
        show(RouteProgress(RouteStep.TRAILS))
        val trails = OverpassTrails(services, addresses.trails, addresses.spareTrails).findTrails(areaAround(line.points, position))
        show(RouteProgress(RouteStep.MATCHING))
        withContext(Dispatchers.Default) { matchTrails(line, position, trails) } ?: throw RouteException(RouteFailure.NO_TRAILS)
    } catch (_: IOException) {
        throw RouteException(RouteFailure.OFFLINE)
    }

    private suspend fun findPlaces(labels: List<MapLabel>, search: PlaceSearch, show: (RouteProgress) -> Unit): List<NamedPlaces> {
        val names = labels.map { it.name }.distinct().take(MAX_NAMES)
        val places = names.withIndex().associate { (index, name) ->
            show(RouteProgress(RouteStep.PLACES, index, names.size))
            name to search.find(name)
        }
        return labels.mapNotNull { label -> places[label.name]?.let { NamedPlaces(label, it) } }
    }
}
