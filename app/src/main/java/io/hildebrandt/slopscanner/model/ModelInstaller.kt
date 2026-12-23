package io.hildebrandt.slopscanner.model

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import io.hildebrandt.slopscanner.R
import java.io.File
import java.security.DigestInputStream
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

private const val FILE_NAME = "gemma-4-E2B-it.litertlm"
private const val REVISION = "c6a1202a829ddd234650c1adaebfa7215c935c8b"
private const val URL = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/$REVISION/$FILE_NAME"
private const val SHA_256 = "3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415"
private const val POLL_INTERVAL_MS = 500L
private const val BUFFER_SIZE = 1 shl 20

/**
 * Downloads the language model once. The system download manager does the transfer, so it survives
 * leaving the app and continues after a lost connection.
 */
class ModelInstaller(private val context: Context) {
    private val downloads = context.getSystemService(DownloadManager::class.java)
    private val partialFile = File(context.getExternalFilesDir(null), "$FILE_NAME.part")
    private var checksumFailed = false

    val modelFile = File(context.getExternalFilesDir(null), FILE_NAME)
    val isInstalled: Boolean get() = modelFile.exists()

    /** Reports the installation state until the model is ready, and verifies a finished download. */
    val states: Flow<ModelState> = flow {
        while (!isInstalled) {
            val download = findDownload()
            if (download?.status == DownloadManager.STATUS_SUCCESSFUL) install(download) else emit(download.toState())
            delay(POLL_INTERVAL_MS)
        }
        emit(ModelState.Ready)
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    fun start() {
        cancel()
        val request = DownloadManager.Request(URL.toUri())
            .setTitle(context.getString(R.string.model_download_title))
            .setDestinationUri(Uri.fromFile(partialFile))
            .setAllowedOverMetered(false)
        downloads.enqueue(request)
    }

    /** Removes the download together with its partial file. */
    fun cancel() {
        checksumFailed = false
        findDownload()?.let { downloads.remove(it.id) }
        partialFile.delete()
    }

    private suspend fun FlowCollector<ModelState>.install(download: Download) {
        emit(ModelState.Verifying)
        checksumFailed = partialFile.sha256() != SHA_256 || !partialFile.renameTo(modelFile)
        downloads.remove(download.id)
    }

    private fun Download?.toState(): ModelState = when {
        checksumFailed || this?.status == DownloadManager.STATUS_FAILED -> ModelState.Failed
        this == null -> ModelState.Missing
        else -> ModelState.Downloading(progress, waiting = status != DownloadManager.STATUS_RUNNING)
    }

    private fun findDownload(): Download? = downloads.query(DownloadManager.Query()).use { cursor ->
        if (!cursor.moveToFirst()) return null
        fun column(name: String) = cursor.getLong(cursor.getColumnIndexOrThrow(name))
        Download(
            id = column(DownloadManager.COLUMN_ID),
            status = column(DownloadManager.COLUMN_STATUS).toInt(),
            loadedBytes = column(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
            totalBytes = column(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),
        )
    }

    private suspend fun File.sha256(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        DigestInputStream(inputStream(), digest).use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (input.read(buffer) >= 0) currentCoroutineContext().ensureActive()
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

private data class Download(val id: Long, val status: Int, val loadedBytes: Long, val totalBytes: Long) {
    val progress: Float get() = if (totalBytes > 0) loadedBytes.toFloat() / totalBytes else 0f
}
