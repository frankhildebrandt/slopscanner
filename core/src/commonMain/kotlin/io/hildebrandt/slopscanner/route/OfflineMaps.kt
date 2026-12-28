package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.storage.newVersion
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
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.SYSTEM

/** The latest maps, which are built again every month. */
private const val DOWNLOADS = "https://github.com/frankhildebrandt/slopscanner-maps/releases/latest/download"

/**
 * The map of an [area]. If it is on the device, the [date] tells how old its data is, like 2026-12-27. During a download
 * the [progress] goes from 0 to 1.
 */
data class OfflineMap(val area: MapArea, val date: String? = null, val progress: Double? = null, val hasFailed: Boolean = false) {
    val isSaved: Boolean get() = date != null
    val isLoading: Boolean get() = progress != null
}

/** The maps in a [folder], and their downloads. Those go on in the [scope] when the screen that started them is closed. */
class OfflineMaps internal constructor(private val folder: Path, private val web: WebClient, private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(MapArea.entries.map { OfflineMap(it) })
    val state: StateFlow<List<OfflineMap>> = _state.asStateFlow()

    private val files = FileSystem.SYSTEM
    private val downloads = mutableMapOf<MapArea, Job>()

    internal val isEmpty: Boolean get() = saved().isEmpty()

    /** Finds out which maps are on the device. */
    fun refresh() {
        scope.launch {
            val dates = withContext(Dispatchers.IO) { saved().associateWith(::dateOf) }
            _state.update { maps -> maps.map { it.copy(date = dates[it.area]) } }
        }
    }

    /**
     * Loads the latest map, also if there is an older one. That stays until the new one is complete. A cancelled download
     * has to end first, because both write to the same file.
     */
    fun download(area: MapArea) {
        val last = downloads[area]
        if (last?.isActive == true) return
        change(area) { it.copy(progress = 0.0, hasFailed = false) }
        downloads[area] = scope.launch {
            last?.join()
            val date = load(area)
            ensureActive()
            change(area) { it.copy(date = date ?: it.date, progress = null, hasFailed = date == null) }
        }
    }

    fun cancel(area: MapArea) {
        downloads[area]?.cancel()
        change(area) { it.copy(progress = null) }
    }

    fun delete(area: MapArea) {
        files.delete(fileOf(area))
        change(area) { it.copy(date = null) }
    }

    /** The maps to search in, one after the other, because each of them takes a lot of memory. */
    internal fun open(): Sequence<RoutePackage> = saved().asSequence().mapNotNull { area ->
        try {
            RoutePackage(fileOf(area))
        } catch (_: IOException) {
            null
        }
    }

    /** Returns the date of the new map, or null if there is none. */
    private suspend fun load(area: MapArea): String? = try {
        files.createDirectories(folder)
        val file = fileOf(area)
        web.download("$DOWNLOADS/${file.name}", file.newVersion) { share -> showProgress(area, share) }
        withContext(Dispatchers.IO) { RoutePackage(file.newVersion).date.also { files.atomicMove(file.newVersion, file) } }
    } catch (_: IOException) {
        null
    } finally {
        files.delete(fileOf(area).newVersion, mustExist = false)
    }

    /** The last news of a download can arrive after it was cancelled. */
    private fun showProgress(area: MapArea, share: Double) = change(area) { if (it.isLoading) it.copy(progress = share) else it }

    private fun saved(): List<MapArea> = MapArea.entries.filter { files.exists(fileOf(it)) }

    private fun fileOf(area: MapArea): Path = folder / "${area.file}.zip"

    /** A damaged map counts as missing, so that it can be loaded again. */
    private fun dateOf(area: MapArea): String? = try {
        RoutePackage(fileOf(area)).date
    } catch (_: IOException) {
        null
    }

    private fun change(area: MapArea, action: (OfflineMap) -> OfflineMap) =
        _state.update { maps -> maps.map { if (it.area == area) action(it) else it } }
}
