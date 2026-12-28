package io.hildebrandt.slopscanner.route

import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.buffer
import okio.source

private const val CONNECT_TIMEOUT_MS = 15_000
private const val READ_TIMEOUT_MS = 60_000
private const val PART_BYTES = 256 * 1024L

/** Uses the connections of the system, which take care of encryption and compression. */
class UrlWebClient : WebClient {
    override suspend fun fetch(address: String, form: String?, maxBytes: Int): WebAnswer = connect(address) {
        if (form != null) {
            doOutput = true
            outputStream.use { it.write(form.encodeToByteArray()) }
        }
        WebAnswer(responseCode, if (responseCode == HttpURLConnection.HTTP_OK) readText(maxBytes) else null)
    }

    override suspend fun download(address: String, file: Path, show: (Double) -> Unit) = connect(address) {
        if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("The server says $responseCode")
        val size = contentLengthLong
        val source = inputStream.source()
        FileSystem.SYSTEM.write(file) {
            var received = 0L
            while (true) {
                val count = source.read(buffer, PART_BYTES)
                if (count < 0) break
                emitCompleteSegments()
                received += count
                if (size > 0) show(received.toDouble() / size)
            }
            if (size > 0 && received != size) throw IOException("The download is not complete")
        }
    }

    /** Disconnecting ends an [action] that is still waiting for the server. */
    private suspend fun <T> connect(address: String, action: HttpURLConnection.() -> T): T = withContext(Dispatchers.IO) {
        val connection = URL(address).openConnection() as HttpURLConnection
        suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { connection.disconnect() }
            try {
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                connection.setRequestProperty("User-Agent", USER_AGENT)
                continuation.resume(connection.action()) { _, _, _ -> }
            } catch (e: IOException) {
                continuation.resumeWithException(e)
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun HttpURLConnection.readText(maxBytes: Int): String? =
        inputStream.source().buffer().use { if (it.request(maxBytes + 1L)) null else it.readUtf8() }
}
