package io.hildebrandt.slopscanner.route

import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okio.IOException
import okio.buffer
import okio.source

private const val CONNECT_TIMEOUT_MS = 15_000
private const val READ_TIMEOUT_MS = 60_000

/** Uses the connections of the system, which take care of encryption and compression. */
class UrlWebClient : WebClient {
    override suspend fun fetch(address: String, form: String?, maxBytes: Int): WebAnswer = withContext(Dispatchers.IO) {
        val connection = URL(address).openConnection() as HttpURLConnection
        suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { connection.disconnect() }
            try {
                continuation.resume(connection.exchange(form, maxBytes)) { _, _, _ -> }
            } catch (e: IOException) {
                continuation.resumeWithException(e)
            }
        }
    }

    private fun HttpURLConnection.exchange(form: String?, maxBytes: Int): WebAnswer = try {
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = READ_TIMEOUT_MS
        setRequestProperty("User-Agent", USER_AGENT)
        if (form != null) {
            doOutput = true
            outputStream.use { it.write(form.encodeToByteArray()) }
        }
        WebAnswer(responseCode, if (responseCode == HttpURLConnection.HTTP_OK) readText(maxBytes) else null)
    } finally {
        disconnect()
    }

    private fun HttpURLConnection.readText(maxBytes: Int): String? =
        inputStream.source().buffer().use { if (it.request(maxBytes + 1L)) null else it.readUtf8() }
}
