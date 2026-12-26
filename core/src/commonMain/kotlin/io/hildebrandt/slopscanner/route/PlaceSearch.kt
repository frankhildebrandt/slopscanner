package io.hildebrandt.slopscanner.route

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val MAX_BYTES = 500_000

/** Tells where on earth something is called by a name. */
internal interface PlaceSearch {
    /** Returns the places with this [name], which can be anywhere. Some searches also return places whose name is only similar. */
    suspend fun find(name: String): List<GeoPoint>
}

/** The services may add whatever they like to their answers. */
internal val tolerantJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

/** Asks Nominatim at this [address], not faster than the [pace]. Answers are kept in the [cache]. */
internal class NominatimSearch(
    private val web: WebClient,
    private val address: String,
    private val cache: AnswerCache,
    private val pace: Pace,
) : PlaceSearch {
    override suspend fun find(name: String): List<GeoPoint> {
        val request = "$address?q=${name.urlEncoded()}&format=jsonv2&limit=40"
        cache[request]?.let { return parsePlaces(it) }
        val answer = pace.next { web.read(request, maxBytes = MAX_BYTES) }
        return parsePlaces(answer).also { cache[request] = answer }
    }
}

@Serializable
private class FoundPlace(val lat: String = "", val lon: String = "")

/** Leaves out places without a position. Fails if the answer is something else. */
internal fun parsePlaces(answer: String): List<GeoPoint> = parse { tolerantJson.decodeFromString<List<FoundPlace>>(answer) }
    .mapNotNull { place -> place.lat.toDoubleOrNull()?.let { lat -> place.lon.toDoubleOrNull()?.let { lon -> GeoPoint(lat, lon) } } }
    .filter { it.isValid }

/** Whatever is wrong with an answer, it is the service that has failed. */
internal fun <T> parse(action: () -> T): T = try {
    action()
} catch (_: SerializationException) {
    throw RouteException(RouteFailure.SERVICE_FAILED)
}
