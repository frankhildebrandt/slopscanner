package io.hildebrandt.slopscanner.route

import kotlinx.coroutines.withTimeoutOrNull
import okio.Path
import kotlin.time.Duration.Companion.seconds

/** What a server has said. The [text] only matters if the [status] tells that all went well. */
class WebAnswer(val status: Int, val text: String?)

/** Talks to servers with the means of the platform. */
interface WebClient {
    /**
     * Fetches an [address], or sends a [form] there. Throws an [okio.IOException] if there is no connection. The text is
     * null if it has more than [maxBytes]. It ends at once if the coroutine is cancelled.
     */
    suspend fun fetch(address: String, form: String?, maxBytes: Int): WebAnswer

    /**
     * Saves what is at an [address] to a [file] and replaces an older one. Meanwhile it shows the share that is done, if the
     * server tells the size. Throws an [okio.IOException] if that fails. It ends at once if the coroutine is cancelled.
     */
    suspend fun download(address: String, file: Path, show: (Double) -> Unit)
}

/** The app and where to reach those who make it, which the services want to know. Nothing in it tells who uses the app. */
internal const val USER_AGENT = "Slopscanner (+https://github.com/frankhildebrandt/slopscanner)"

/** A server that needs longer than this has too much to do. */
private val TIMEOUT = 60.seconds

/** Why a route could not be found or saved. */
enum class RouteFailure { LIMIT_REACHED, READ_FAILED, NO_NAMES, NOT_FOUND, NOT_IN_MAPS, TOO_LARGE, NO_TRAILS, BUSY, OFFLINE, SERVICE_FAILED, NOT_SAVED }

internal class RouteException(val failure: RouteFailure) : Exception(failure.name)

internal const val OK = 200
private const val TOO_MANY_REQUESTS = 429
private const val UNAVAILABLE = 503
private const val TIMED_OUT = 504

/** Returns the text of the answer. Nothing is tried again, because that is what overloads a server. */
internal suspend fun WebClient.read(address: String, form: String? = null, maxBytes: Int): String {
    val answer = withTimeoutOrNull(TIMEOUT) { fetch(address, form, maxBytes) } ?: throw RouteException(RouteFailure.BUSY)
    return when (answer.status) {
        OK -> answer.text ?: throw RouteException(RouteFailure.TOO_LARGE)
        TOO_MANY_REQUESTS, UNAVAILABLE, TIMED_OUT -> throw RouteException(RouteFailure.BUSY)
        else -> throw RouteException(RouteFailure.SERVICE_FAILED)
    }
}

/** Letters and digits stay, and everything else is written as its bytes. */
internal fun String.urlEncoded(): String = encodeToByteArray().joinToString("") { byte ->
    val char = byte.toInt().toChar()
    if (char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9') char.toString()
    else "%" + byte.toUByte().toString(16).uppercase().padStart(2, '0')
}
