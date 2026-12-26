package io.hildebrandt.slopscanner.model

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.recognition.MODEL_FILE_NAME
import io.hildebrandt.slopscanner.recognition.MODEL_SHA256
import io.hildebrandt.slopscanner.recognition.MODEL_URL
import io.hildebrandt.slopscanner.recognition.modelProgress
import java.io.File
import java.io.IOException
import java.security.DigestInputStream
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

private const val POLL_INTERVAL_MS = 500L
private const val BUFFER_SIZE = 1 shl 20

private enum class Action { RESUME, START, CANCEL }

/** The whole app follows one download, even when the document that started it has been closed. */
class ModelInstaller internal constructor(
    val modelFile: File,
    private val downloads: ModelDownloads,
    scope: CoroutineScope,
    private val expectedHash: String = MODEL_SHA256,
) {
    constructor(context: Context) : this(
        File(context.getExternalFilesDir(null), MODEL_FILE_NAME), SystemDownloads(context), CoroutineScope(Dispatchers.IO),
    )

    private val partialFile = File("${modelFile.path}.part")
    private val actions = Channel<Action>(Channel.UNLIMITED)
    private val state = MutableStateFlow<ModelState>(if (modelFile.isFile) ModelState.Ready else ModelState.Missing)
    val states = state.asStateFlow()

    init {
        // Stop the previous poll or checksum before touching the same file again.
        if (state.value != ModelState.Ready) scope.launch {
            actions.receiveAsFlow().onStart { emit(Action.RESUME) }.collectLatest { action ->
                state.value = try {
                    follow(action)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // The system download service may itself be unavailable, including during cleanup.
                    if (modelFile.isFile) ModelState.Ready else ModelState.Failed
                }
            }
        }
    }

    fun start() {
        if (state.value != ModelState.Ready) actions.trySend(Action.START)
    }

    fun cancel() {
        if (state.value != ModelState.Ready) actions.trySend(Action.CANCEL)
    }

    private suspend fun follow(action: Action): ModelState {
        if (modelFile.isFile) return ModelState.Ready
        var download = downloads.find(partialFile)
        if (action == Action.CANCEL || action == Action.START && download?.status == DownloadManager.STATUS_FAILED) {
            download?.let { downloads.remove(it.id) }
            partialFile.delete()
            if (action == Action.CANCEL) return ModelState.Missing
            download = null
        }
        if (download == null && partialFile.isFile) {
            // The system can forget a completed transfer before we get to verify it.
            val recovered = install(id = null)
            if (recovered == ModelState.Ready || action != Action.START) return recovered
        }
        if (action == Action.START && download == null) {
            downloads.enqueue(partialFile)
            download = downloads.find(partialFile) ?: return ModelState.Failed
        }
        while (download != null) {
            when (download.status) {
                DownloadManager.STATUS_SUCCESSFUL -> return install(download.id)
                DownloadManager.STATUS_FAILED -> return ModelState.Failed
            }
            state.value = ModelState.Downloading(
                modelProgress(download.loadedBytes, download.totalBytes).toFloat(),
                waiting = download.status != DownloadManager.STATUS_RUNNING,
            )
            delay(POLL_INTERVAL_MS)
            download = downloads.find(partialFile)
        }
        return ModelState.Missing
    }

    private suspend fun install(id: Long?): ModelState {
        state.value = ModelState.Verifying
        val valid = try {
            partialFile.sha256() == expectedHash
        } catch (_: IOException) {
            false
        }
        currentCoroutineContext().ensureActive()
        val installed = valid && partialFile.renameTo(modelFile)
        if (!installed) partialFile.delete()
        id?.let(downloads::remove)
        return if (installed) ModelState.Ready else ModelState.Failed
    }
}

private suspend fun File.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    DigestInputStream(inputStream(), digest).use { input ->
        val buffer = ByteArray(BUFFER_SIZE)
        while (input.read(buffer) >= 0) currentCoroutineContext().ensureActive()
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

internal data class Download(val id: Long, val status: Int, val loadedBytes: Long, val totalBytes: Long)

internal interface ModelDownloads {
    fun enqueue(file: File)
    fun find(file: File): Download?
    fun remove(id: Long)
}

private class SystemDownloads(private val context: Context) : ModelDownloads {
    private val downloads = context.getSystemService(DownloadManager::class.java)

    override fun enqueue(file: File) {
        val request = DownloadManager.Request(MODEL_URL.toUri())
            .setTitle(context.getString(R.string.model_download_title))
            .setDestinationUri(Uri.fromFile(file))
            .setAllowedOverMetered(false)
        if (downloads.enqueue(request) < 0) throw IOException("Could not start the model download")
    }

    override fun remove(id: Long) {
        downloads.remove(id)
    }

    override fun find(file: File): Download? {
        val cursor = downloads.query(DownloadManager.Query()) ?: throw IOException("Could not query downloads")
        cursor.use {
            fun number(name: String) = cursor.getLong(cursor.getColumnIndexOrThrow(name))
            val destination = Uri.fromFile(file).toString()
            while (cursor.moveToNext()) {
                // Pending transfers may have no local URI yet.
                val local = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
                if (local != null && local != destination) continue
                if (local == null && cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_URI)) != MODEL_URL) continue
                return Download(
                    id = number(DownloadManager.COLUMN_ID),
                    status = number(DownloadManager.COLUMN_STATUS).toInt(),
                    loadedBytes = number(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
                    totalBytes = number(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),
                )
            }
            return null
        }
    }
}
