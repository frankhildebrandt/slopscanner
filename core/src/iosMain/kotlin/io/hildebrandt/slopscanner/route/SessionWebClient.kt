package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.apple.toByteArray
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import okio.Buffer
import okio.IOException
import platform.Foundation.HTTPBody
import platform.Foundation.HTTPMethod
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSURLSessionDataDelegateProtocol
import platform.Foundation.NSURLSessionDataTask
import platform.Foundation.NSURLSessionTask
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.setValue
import platform.darwin.NSObject

/** Uses the connections of the system, which take care of encryption and compression. Nothing is stored between them. */
class SessionWebClient : WebClient {
    override suspend fun fetch(address: String, form: String?, maxBytes: Int): WebAnswer = suspendCancellableCoroutine { continuation ->
        val request = NSMutableURLRequest(checkNotNull(NSURL.URLWithString(address))).apply {
            setValue(USER_AGENT, forHTTPHeaderField = "User-Agent")
            if (form != null) {
                HTTPMethod = "POST"
                HTTPBody = NSString.create(string = form).dataUsingEncoding(NSUTF8StringEncoding)
                setValue("application/x-www-form-urlencoded", forHTTPHeaderField = "Content-Type")
            }
        }
        val session = NSURLSession.sessionWithConfiguration(
            NSURLSessionConfiguration.ephemeralSessionConfiguration, Answer(continuation, maxBytes), delegateQueue = null,
        )
        continuation.invokeOnCancellation { session.invalidateAndCancel() }
        session.dataTaskWithRequest(request).resume()
        session.finishTasksAndInvalidate()
    }
}

/** Collects an answer piece by piece, so that one that never ends does not fill the memory. */
private class Answer(private val continuation: CancellableContinuation<WebAnswer>, private val maxBytes: Int) :
    NSObject(), NSURLSessionDataDelegateProtocol {
    private val received = Buffer()

    override fun URLSession(session: NSURLSession, dataTask: NSURLSessionDataTask, didReceiveData: NSData) {
        received.write(didReceiveData.toByteArray())
        if (received.size > maxBytes) dataTask.cancel()
    }

    override fun URLSession(session: NSURLSession, task: NSURLSessionTask, didCompleteWithError: NSError?) {
        val status = (task.response as? NSHTTPURLResponse)?.statusCode?.toInt()
        when {
            !continuation.isActive -> Unit
            status != null && received.size > maxBytes -> continuation.resume(WebAnswer(status, null)) { _, _, _ -> }
            status == null || didCompleteWithError != null ->
                continuation.resumeWithException(IOException(didCompleteWithError?.localizedDescription ?: "No answer"))
            else -> continuation.resume(WebAnswer(status, received.readUtf8())) { _, _, _ -> }
        }
    }
}
