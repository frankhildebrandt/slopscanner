package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.apple.toByteArray
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import okio.Buffer
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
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
import platform.Foundation.NSURLSessionDelegateProtocol
import platform.Foundation.NSURLSessionDownloadDelegateProtocol
import platform.Foundation.NSURLSessionDownloadTask
import platform.Foundation.NSURLSessionTask
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.setValue
import platform.darwin.NSObject

/** Uses the connections of the system, which take care of encryption and compression. Nothing is stored between them. */
class SessionWebClient : WebClient {
    override suspend fun fetch(address: String, form: String?, maxBytes: Int): WebAnswer = suspendCancellableCoroutine { continuation ->
        val request = requestTo(address).apply {
            if (form != null) {
                HTTPMethod = "POST"
                HTTPBody = NSString.create(string = form).dataUsingEncoding(NSUTF8StringEncoding)
                setValue("application/x-www-form-urlencoded", forHTTPHeaderField = "Content-Type")
            }
        }
        continuation.start(Answer(continuation, maxBytes)) { dataTaskWithRequest(request) }
    }

    override suspend fun download(address: String, file: Path, show: (Double) -> Unit): Unit = suspendCancellableCoroutine { continuation ->
        continuation.start(Download(continuation, file, show)) { downloadTaskWithRequest(requestTo(address)) }
    }

    private fun requestTo(address: String) = NSMutableURLRequest(checkNotNull(NSURL.URLWithString(address))).apply {
        setValue(USER_AGENT, forHTTPHeaderField = "User-Agent")
    }

    /** Runs a single task that ends with its coroutine. */
    private fun CancellableContinuation<*>.start(delegate: NSURLSessionDelegateProtocol, createTask: NSURLSession.() -> NSURLSessionTask) {
        val session = NSURLSession.sessionWithConfiguration(
            NSURLSessionConfiguration.ephemeralSessionConfiguration, delegate, delegateQueue = null,
        )
        invokeOnCancellation { session.invalidateAndCancel() }
        session.createTask().resume()
        session.finishTasksAndInvalidate()
    }
}

/** Moves the finished download to its [file], because the system deletes its own copy right after telling about it. */
private class Download(private val continuation: CancellableContinuation<Unit>, private val file: Path, private val show: (Double) -> Unit) :
    NSObject(), NSURLSessionDownloadDelegateProtocol {
    private var failure: IOException? = null

    override fun URLSession(
        session: NSURLSession, downloadTask: NSURLSessionDownloadTask,
        didWriteData: Long, totalBytesWritten: Long, totalBytesExpectedToWrite: Long,
    ) {
        if (totalBytesExpectedToWrite > 0) show(totalBytesWritten.toDouble() / totalBytesExpectedToWrite)
    }

    override fun URLSession(session: NSURLSession, downloadTask: NSURLSessionDownloadTask, didFinishDownloadingToURL: NSURL) {
        val status = (downloadTask.response as? NSHTTPURLResponse)?.statusCode?.toInt()
        try {
            if (status != OK) throw IOException("The server says $status")
            FileSystem.SYSTEM.atomicMove(checkNotNull(didFinishDownloadingToURL.path).toPath(), file)
        } catch (e: IOException) {
            failure = e
        }
    }

    override fun URLSession(session: NSURLSession, task: NSURLSessionTask, didCompleteWithError: NSError?) {
        val problem = failure ?: didCompleteWithError?.let { IOException(it.localizedDescription) }
        if (problem == null) continuation.resume(Unit) { _, _, _ -> } else continuation.resumeWithException(problem)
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
