package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.scaled
import io.hildebrandt.slopscanner.page.toPixels
import io.hildebrandt.slopscanner.page.width
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.session.Scanner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.IOException
import okio.Path
import kotlin.math.roundToInt

/** The longest edge of the photo on which the line is traced. More only takes longer. */
private const val MAP_EDGE = 1700

private const val EXTENSION = "gpx"

/**
 * The [taps] of the user, the [line] between them and the [route] on earth. All places on the photo are shares of its
 * width and height. While a route is being searched, there is a [progress], and if that did not work, a [failure].
 */
data class RouteState(
    val taps: List<Corner> = emptyList(),
    val line: List<Corner> = emptyList(),
    val isTracing: Boolean = false,
    val progress: RouteProgress? = null,
    val route: FoundRoute? = null,
    val failure: RouteFailure? = null,
) {
    val canSearch: Boolean get() = line.isNotEmpty() && !isTracing && progress == null

    /** Whether more taps are needed before a line can be drawn. */
    val needsTaps: Boolean get() = taps.size < MIN_TAPS
}

/** A copy of the photo that is just large enough to trace a line on it, and the scale back to the photo. */
private class RouteMap(val pixels: Pixels, val photoScale: Double) {
    fun toPixels(place: Corner) = Corner(place.x * pixels.width, place.y * pixels.height)

    fun toShares(place: Corner) = Corner(place.x / pixels.width, place.y / pixels.height)
}

/**
 * The search for a hiking route on the map of a [file]. The user taps along the route, which works without a network.
 * Nothing is sent before [search]. The route that was found last is kept with the page and shown again the next time.
 * Everything else ends with the [viewScope], which has to run on the main thread. Every new route is given to [onFound].
 */
class OpenRoute internal constructor(
    val file: Path,
    private val app: Scanner,
    private val viewScope: CoroutineScope,
    private val onFound: (FoundRoute) -> Unit = {},
) {
    private val _state = MutableStateFlow(RouteState())
    val state: StateFlow<RouteState> = _state.asStateFlow()

    private val loader = app.platform.photoLoader
    private var map: RouteMap? = null
    private var traced: TracedLine? = null
    private var work: Job? = null
    private val saved = RouteFile(file)

    init {
        viewScope.launch { withContext(Dispatchers.IO) { saved.load() }?.let { _state.compareAndSet(RouteState(), it) } }
    }

    /** Continues the line to this [place]. Does nothing during a search or once a route is found, which a slip must not discard. */
    fun tap(place: Corner) {
        if (state.value.run { progress == null && route == null }) changeTaps(state.value.taps + place)
    }

    /** Takes back what was found, or else the last tap. A route stays saved until another one is found. */
    fun undo() {
        val (taps, route) = state.value.run { taps to route }
        when {
            route == null -> changeTaps(taps.dropLast(1))
            traced == null -> changeTaps(taps)
            else -> _state.update { it.copy(route = null) }
        }
    }

    /** Looks for the route on earth. Asks services on the internet, but only this once. */
    fun search() {
        val line = traced
        if (line == null || !state.value.canSearch) return
        _state.update { it.copy(progress = RouteProgress(RouteStep.READING), route = null, failure = null) }
        work = viewScope.launch {
            try {
                val map = openMap()
                val route = app.routeFinder.find(loader.load(file), line, map.photoScale) { progress -> _state.update { it.copy(progress = progress) } }
                show(route.copy(parts = route.parts.map { part -> part.copy(line = part.line.map(map::toShares)) }))
            } catch (e: RouteException) {
                _state.update { it.copy(progress = null, failure = e.failure) }
            }
        }
    }

    /** Stops the search. The line stays, and if it is still being traced, that goes on. */
    fun stop() {
        if (state.value.progress == null) return
        work?.cancel()
        _state.update { it.copy(progress = null) }
    }

    /** Writes the route to a GPX file, which replaces the last export. Its [name] has no extension. */
    @Throws(IOException::class, CancellationException::class)
    suspend fun export(name: String, texts: GpxTexts): Path = withContext(Dispatchers.IO) {
        val route = state.value.route ?: throw IOException("There is no route")
        app.exports.write("$name.$EXTENSION", route.toGpx(texts).encodeToByteArray())
    }

    private suspend fun show(route: FoundRoute) {
        withContext(Dispatchers.IO) { saved.save(state.value.taps, state.value.line, route) }
        _state.update { it.copy(progress = null, route = route) }
        onFound(route)
    }

    private fun changeTaps(taps: List<Corner>) {
        work?.cancel()
        traced = null
        _state.value = RouteState(taps, isTracing = taps.size >= MIN_TAPS)
        if (taps.size < MIN_TAPS) return
        work = viewScope.launch {
            val map = openMap()
            val line = withContext(Dispatchers.Default) { traceLine(map.pixels, taps.map(map::toPixels)) }
            traced = line
            _state.update { it.copy(line = line.points.map(map::toShares), isTracing = false) }
        }
    }

    private suspend fun openMap(): RouteMap = map ?: withContext(Dispatchers.Default) { loader.load(file).toMap() }.also { map = it }
}

private fun Photo.toMap(): RouteMap {
    val scale = maxOf(maxOf(width, height).toDouble() / MAP_EDGE, 1.0)
    val copy = if (scale == 1.0) this else scaled((width / scale).roundToInt(), (height / scale).roundToInt())
    return RouteMap(copy.toPixels(), scale)
}
