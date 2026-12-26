package io.hildebrandt.slopscanner.route

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val MAX_BYTES = 500_000
private const val MAX_PLACES = 40

/** Routes and hotel reminders share the same limit of one request per second. */
private val SEARCH_PAUSE = 1_100.milliseconds

/** A place on earth and its full [name] with the address. */
internal class NamedPlace(val name: String, val point: GeoPoint)

/** The services may add whatever they like to their answers. */
internal val tolerantJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

/** Looks up places for the whole app. Only the [web] client for a route counts towards the daily limit. */
internal class NominatimSearch(
    private val cache: AnswerCache,
    private val pace: Pace = Pace(SEARCH_PAUSE),
) {
    /** Returns all places with this [name], the most likely one first. */
    suspend fun find(web: WebClient, address: String, name: String): List<NamedPlace> {
        val request = "$address?q=${name.urlEncoded()}&format=jsonv2&limit=$MAX_PLACES"
        return pace.next(cached = { cachedPlaces(request) }) {
            withContext(Dispatchers.IO) {
                val answer = web.read(request, maxBytes = MAX_BYTES)
                parsePlaces(answer).also { cache[request] = answer }
            }
        }
    }

    /** Older caches could contain an incomplete answer after a crash. Ask once more to replace it. */
    private suspend fun cachedPlaces(request: String): List<NamedPlace>? = withContext(Dispatchers.IO) {
        try {
            cache[request]?.let(::parsePlaces)
        } catch (_: RouteException) {
            null
        }
    }
}

@Serializable
private class FoundPlace(val lat: String = "", val lon: String = "", @SerialName("display_name") val name: String = "")

/** Leaves out places without a position. Fails if the answer is something else. */
internal fun parsePlaces(answer: String): List<NamedPlace> = parse { tolerantJson.decodeFromString<List<FoundPlace>>(answer) }
    .asSequence()
    .mapNotNull { place -> place.lat.toDoubleOrNull()?.let { lat -> place.lon.toDoubleOrNull()?.let { lon -> NamedPlace(place.name, GeoPoint(lat, lon)) } } }
    .filter { it.point.isValid }
    .distinctBy { it.point }
    .take(MAX_PLACES)
    .toList()

/** Whatever is wrong with an answer, it is the service that has failed. */
internal fun <T> parse(action: () -> T): T = try {
    action()
} catch (_: SerializationException) {
    throw RouteException(RouteFailure.SERVICE_FAILED)
}
