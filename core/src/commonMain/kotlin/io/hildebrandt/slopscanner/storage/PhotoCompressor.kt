package io.hildebrandt.slopscanner.storage

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.IOException

/**
 * The [use] is null until it has been measured. While photos are being compressed, [remaining] tells how many documents
 * are left. If the last attempt [hasFailed], some of them are as they were.
 */
data class CompressionState(val use: StorageUse? = null, val remaining: Int = 0, val hasFailed: Boolean = false) {
    val isRunning: Boolean get() = remaining > 0
}

/** Makes room by compressing the photos of older scans. The [scope] has to outlive the screen that shows it. */
class PhotoCompressor(private val scans: ScanStore, private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(CompressionState())
    val state: StateFlow<CompressionState> = _state.asStateFlow()

    fun measure() {
        scope.launch { showUse() }
    }

    /** Compresses all scans that are at least so many days old. Does nothing if that is going on already. */
    fun compress(minDays: Int) {
        val ids = state.value.use?.findCompressible(minDays).orEmpty()
        if (state.value.isRunning || ids.isEmpty()) return
        _state.update { it.copy(remaining = ids.size, hasFailed = false) }
        scope.launch {
            val hasFailed = !compress(ids)
            showUse()
            _state.update { it.copy(remaining = 0, hasFailed = hasFailed) }
        }
    }

    /** Returns false if the disk is too full. */
    private suspend fun compress(ids: List<String>): Boolean = try {
        ids.forEachIndexed { index, id ->
            _state.update { it.copy(remaining = ids.size - index) }
            scans.compress(id)
        }
        true
    } catch (_: IOException) {
        false
    }

    private suspend fun showUse() {
        val use = scans.measure()
        _state.update { it.copy(use = use) }
    }
}
