package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.document.today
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

/**
 * The region comes from names on the map or from manual calibration. Only the automatic search sends names.
 * Both searches request trails in the rounded area around the line and share one daily [limit].
 */
internal class RouteFinder(
    private val textLocator: TextLocator,
    private val web: WebClient,
    private val places: NominatimSearch,
    private val limit: DailyLimit,
) {
    /** Two documents must not both spend the last search of the day. */
    private val searches = Mutex()

    /** The [line] was traced on a copy of the [photo] that is [photoScale] times smaller. */
    suspend fun find(photo: Photo, line: TracedLine, photoScale: Double, show: (RouteProgress) -> Unit): FoundRoute =
        search(line, show, fixed = null) {
            show(RouteProgress(RouteStep.READING))
            val labels = withContext(Dispatchers.Default) { textLocator.readLabels(photo, line.points, photoScale) }
            if (labels.size < MIN_NAMES) throw RouteException(RouteFailure.NO_NAMES)
            labels
        }

    /** No second photo load, OCR or place lookup, even if no trails are found. */
    suspend fun findCalibrated(line: TracedLine, position: Similarity, show: (RouteProgress) -> Unit): FoundRoute =
        search(line, show, fixed = position) { emptyList() }

    private suspend fun search(
        line: TracedLine,
        show: (RouteProgress) -> Unit,
        fixed: Similarity?,
        readLabels: suspend () -> List<MapLabel>,
    ): FoundRoute = searches.withLock {
        try {
            if (withContext(Dispatchers.IO) { limit.isReached }) throw RouteException(RouteFailure.LIMIT_REACHED)
            if (line.points.length() == 0.0) throw RouteException(RouteFailure.NO_TRAILS)
            val labels = readLabels()
            val addresses = web.findAddresses()
            val services = CountedWebClient(web, limit)
            val position = fixed ?: run {
                val names = labels.mapIndexed { index, label ->
                    show(RouteProgress(RouteStep.PLACES, index, labels.size))
                    NamedPlaces(label, places.find(services, addresses.places, label.name).map { it.point })
                }
                withContext(Dispatchers.Default) { locate(names) } ?: throw RouteException(RouteFailure.NOT_FOUND)
            }
            show(RouteProgress(RouteStep.TRAILS))
            val trails = withContext(Dispatchers.IO) {
                OverpassTrails(services, addresses.trails, addresses.spareTrails).findTrails(areaAround(line.points, position))
            }
            val date = today().toString()
            show(RouteProgress(RouteStep.MATCHING))
            withContext(Dispatchers.Default) {
                val route = if (fixed == null) matchTrails(line, position, trails) else matchCalibrated(line, position, trails)
                route?.copy(checkedOn = date) ?: throw RouteException(RouteFailure.NO_TRAILS)
            }
        } catch (_: IOException) {
            throw RouteException(RouteFailure.OFFLINE)
        }
    }
}
