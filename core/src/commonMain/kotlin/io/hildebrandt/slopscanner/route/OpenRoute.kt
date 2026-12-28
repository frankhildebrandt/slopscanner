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
import kotlinx.coroutines.ensureActive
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

/** Tracing allocates a few arrays the size of the map. A new tap should not double that while the old trace winds down. */
private val tracing = Dispatchers.Default.limitedParallelism(1)

/**
 * The [taps] of the user, the [line] between them and the [route] on earth. All places on the photo are shares of its
 * width and height. While a route is being searched, there is a [progress], and if that did not work, a [failure]. The next
 * search [usesMaps] on the device, if there are any that were not searched for this line before.
 */
data class RouteState(
    val taps: List<Corner> = emptyList(),
    val line: List<Corner> = emptyList(),
    val isTracing: Boolean = false,
    val progress: RouteProgress? = null,
    val route: FoundRoute? = null,
    val failure: RouteFailure? = null,
    val isSaving: Boolean = false,
    val anchors: List<MapAnchor> = emptyList(),
    val calibration: CalibrationDraft? = null,
    val calibratedMeters: Double? = null,
    val usesMaps: Boolean = false,
) {
    val canSearch: Boolean get() = line.isNotEmpty() && !isTracing && progress == null && !isSaving && calibration == null
    val canCalibrate: Boolean get() = canSearch && route == null
    val canUndo: Boolean get() = when {
        calibration != null -> calibration.pending == null && calibration.anchors.isNotEmpty()
        else -> taps.isNotEmpty() && progress == null && !isSaving
    }
    val canRetryTracing: Boolean get() = failure == RouteFailure.READ_FAILED && line.isEmpty()

    /** Whether more taps are needed before a line can be drawn. */
    val needsTaps: Boolean get() = taps.size < MIN_TAPS
}

/** A copy of the photo that is just large enough to trace a line on it, and the scale back to the photo. */
private class RouteMap(val pixels: Pixels, val photoScale: Double) {
    fun toPixels(place: Corner) = Corner(place.x * pixels.width, place.y * pixels.height)

    fun toShares(place: Corner) = Corner(place.x / pixels.width, place.y / pixels.height)

    fun calibration(anchors: List<MapAnchor>) = calibrate(anchors, pixels.width, pixels.height)
}

/**
 * The search for a hiking route on the map of a [file]. The user taps along the route, which works without a network.
 * Nothing is sent before [search]. The route that was found last is kept with the page and shown again the next time.
 * Everything else ends with the [viewScope], which has to run on the main thread. Every saved route is given to [onFound].
 */
class OpenRoute internal constructor(
    val file: Path,
    private val app: Scanner,
    private val viewScope: CoroutineScope,
    private val onFound: (FoundRoute) -> Unit = {},
    draft: RouteState? = null,
) {
    private val _state = MutableStateFlow(draft ?: RouteState(usesMaps = hasMaps()))
    val state: StateFlow<RouteState> = _state.asStateFlow()

    private val loader = app.platform.photoLoader
    private var map: RouteMap? = null
    private var traced: TracedLine? = null
    private var work: Job? = null
    private val restoring = viewScope.launch {
        if (draft == null) app.scans.loadRoute(file)?.let { _state.value = it }
    }

    init {
        if (draft != null) changeTaps(draft.taps)
    }

    /** Continues the line to this [place]. Does nothing during a search or once a route is found, which a slip must not discard. */
    fun tap(place: Corner) {
        if (place.x !in 0.0..1.0 || place.y !in 0.0..1.0) return
        val current = state.value
        if (current.progress != null || current.route != null) return
        val draft = current.calibration
        if (draft == null) changeTaps(current.taps + place)
        else if (draft.pending == null && draft.anchors.size < 3) {
            _state.value = current.copy(calibration = draft.copy(pending = place))
        }
    }

    /** Takes back what was found, or else the last tap. A route stays saved until another one is found. */
    fun undo() {
        if (!state.value.canUndo) return
        val current = state.value
        val draft = current.calibration
        when {
            draft != null -> editCalibration(draft.anchors.dropLast(1))
            current.route == null -> changeTaps(current.taps.dropLast(1))
            traced == null -> changeTaps(current.taps)
            else -> _state.value = current.copy(route = null, failure = null).withEstimate()
        }
    }

    /** A draft never changes the traced line or contacts a service. */
    fun beginCalibration() {
        if (state.value.canCalibrate) editCalibration(state.value.anchors)
    }

    fun addAnchor(point: GeoPoint) {
        val draft = state.value.calibration ?: return
        val pending = draft.pending ?: return
        if (!point.isValid) return
        val anchor = MapAnchor(pending, point)
        val index = draft.editingIndex
        if (index == null) editCalibration(draft.anchors + anchor)
        else editCalibration(draft.anchors.toMutableList().apply { set(index, anchor) })
    }

    /** A typo in the first point should not require entering all the other points again. */
    fun editAnchor(index: Int) {
        val draft = state.value.calibration ?: return
        val anchor = draft.anchors.getOrNull(index) ?: return
        if (draft.pending == null) _state.update { it.copy(calibration = draft.copy(pending = anchor.photo, editingIndex = index)) }
    }

    fun removeAnchor() {
        val draft = state.value.calibration ?: return
        val index = draft.editingIndex ?: return
        editCalibration(draft.anchors.filterIndexed { i, _ -> i != index })
    }

    fun cancelAnchor() {
        _state.update { it.copy(calibration = it.calibration?.copy(pending = null, editingIndex = null)) }
    }

    fun cancelCalibration() {
        _state.update { it.copy(calibration = null) }
    }

    fun applyCalibration() {
        val draft = state.value.calibration ?: return
        if (draft.canApply) _state.update { it.copy(anchors = draft.anchors, failure = null, calibration = null, usesMaps = hasMaps()).withEstimate() }
    }

    fun clearCalibration() {
        if (state.value.calibration != null || state.value.canCalibrate) {
            _state.update { it.copy(anchors = emptyList(), calibration = null, calibratedMeters = null, failure = null, usesMaps = hasMaps()) }
        }
    }

    private fun editCalibration(anchors: List<MapAnchor>) {
        val result = map?.calibration(anchors) ?: return
        _state.update { it.copy(calibration = CalibrationDraft(anchors, result.issue)) }
    }

    private fun hasMaps() = !app.offlineMaps.isEmpty

    private fun RouteState.withEstimate(): RouteState {
        if (anchors.isEmpty()) return this
        val position = map?.calibration(anchors)?.position ?: return this
        return copy(calibratedMeters = traced?.points?.map(position::toMap)?.groundLength())
    }

    /** Tries to read the photo for the same taps again, without starting an online search. */
    fun retryTracing() {
        if (state.value.canRetryTracing) changeTaps(state.value.taps)
    }

    /** Looks for the route on earth, first in the maps on the device. Without them or after that, it asks services on the internet, but only this once. */
    fun search() {
        val line = traced
        if (line == null || !state.value.canSearch) return
        val anchors = state.value.anchors
        val position = if (anchors.isEmpty()) null else map?.calibration(anchors)?.position ?: run {
            // A resized or damaged page must never trigger a place-name search without consent.
            editCalibration(anchors)
            return
        }
        val inMaps = state.value.usesMaps
        val step = if (position == null) RouteStep.READING else RouteStep.TRAILS
        _state.update { it.copy(progress = RouteProgress(step), route = null, failure = null) }
        work = runStep {
            val map = openMap()
            val showProgress: (RouteProgress) -> Unit = { progress ->
                ensureActive()
                _state.update { it.copy(progress = progress) }
            }
            val route = if (position == null) app.routeFinder.find(loader.load(file), line, map.photoScale, inMaps, showProgress)
                else app.routeFinder.findCalibrated(line, position, inMaps, showProgress)
            ensureActive()
            show(route.copy(parts = route.parts.map { part -> part.copy(line = part.line.map(map::toShares)) }))
        }
    }

    /** Stops the search. The line stays, and if it is still being traced, that goes on. */
    fun stop() {
        if (state.value.progress == null) return
        work?.cancel()
        _state.update { it.copy(progress = null) }
    }

    /** A saved result is rotated on disk. A draft belongs only to the same page in this open document. */
    internal fun draftForTurn(): RouteState? {
        val current = state.value
        if (current.route != null && current.failure != RouteFailure.NOT_SAVED) return null
        if (current.taps.isEmpty() && current.anchors.isEmpty()) return null
        return RouteState(current.taps.map { it.turned() }, anchors = current.anchors.map { it.turned() })
    }

    /** The page or its draft has gone away, so even an unfinished trace is no longer needed. */
    internal fun close() {
        work?.cancel()
        restoring.cancel()
    }

    /** Writes the route to a new GPX file. Its [name] has no extension. */
    @Throws(IOException::class, CancellationException::class)
    suspend fun export(name: String, texts: GpxTexts): Path = withContext(Dispatchers.IO) {
        val route = state.value.route ?: throw IOException("There is no route")
        app.exports.write("$name.$EXTENSION", route.toGpx(texts).encodeToByteArray())
    }

    /** Once the result is visible, finish saving even if the screen closes. A failed save still allows sharing the GPX. */
    private fun show(route: FoundRoute) {
        val result = state.value.copy(progress = null, route = route, calibratedMeters = null, usesMaps = false)
        _state.value = result.copy(isSaving = true)
        app.scope.launch {
            try {
                app.scans.saveRoute(file, result)
                onFound(route)
                _state.value = result
            } catch (_: IOException) {
                _state.value = result.copy(failure = RouteFailure.NOT_SAVED)
            }
        }
    }

    private fun changeTaps(taps: List<Corner>) {
        work?.cancel()
        traced = null
        _state.value = RouteState(taps, isTracing = taps.size >= MIN_TAPS, anchors = state.value.anchors, usesMaps = hasMaps())
        if (taps.size < MIN_TAPS) return
        work = runStep {
            // Accept taps straight away on a new map, but a saved route takes precedence over early taps.
            restoring.join()
            if (state.value.route != null) return@runStep
            val map = openMap()
            val line = withContext(tracing) { traceLine(map.pixels, taps.map(map::toPixels)) { ensureActive() } }
            traced = line
            _state.update { it.copy(line = line.points.map(map::toShares), isTracing = false).withEstimate() }
        }
    }

    private fun runStep(action: suspend CoroutineScope.() -> Unit) = viewScope.launch {
        val failure = try {
            action()
            return@launch
        } catch (e: RouteException) {
            e.failure
        } catch (_: IOException) {
            RouteFailure.READ_FAILED
        }
        // A platform operation may fail after cancellation, when a different tap or search is already current.
        ensureActive()
        _state.update { it.copy(isTracing = false, progress = null, failure = failure, usesMaps = false) }
    }

    private suspend fun openMap(): RouteMap = map ?: withContext(Dispatchers.Default) { loader.load(file).toMap() }.also { map = it }
}

private fun Photo.toMap(): RouteMap {
    val scale = maxOf(maxOf(width, height).toDouble() / MAP_EDGE, 1.0)
    val copy = if (scale == 1.0) this else scaled((width / scale).roundToInt().coerceAtLeast(1), (height / scale).roundToInt().coerceAtLeast(1))
    return RouteMap(copy.toPixels(), scale)
}
