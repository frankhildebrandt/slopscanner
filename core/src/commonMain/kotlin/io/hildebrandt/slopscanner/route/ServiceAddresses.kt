package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.storage.parseProperties
import kotlinx.coroutines.withTimeoutOrNull
import okio.IOException
import kotlin.time.Duration.Companion.seconds

/** A file in the repository of the app, with which other services can be chosen without an update. */
private const val ADDRESS_FILE = "https://raw.githubusercontent.com/frankhildebrandt/slopscanner/main/route-services.properties"
private const val PLACES_KEY = "places"
private const val TRAILS_KEY = "trails"
private const val SPARE_TRAILS_KEY = "spareTrails"
private const val MAX_BYTES = 4_096
private val TIMEOUT = 5.seconds

/** A server name, maybe a port, and a path. An address with a user, a query or a fragment is not accepted. */
private const val LABEL = """[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"""
private val ADDRESS = Regex("""https://($LABEL(?:\.$LABEL)+)(?::([0-9]{1,5}))?(?:/[A-Za-z0-9._~/-]*)?""")

private fun validAddress(address: String): Boolean {
    val match = ADDRESS.matchEntire(address) ?: return false
    val (host, port) = match.destructured
    return host.length <= 253 && (port.isEmpty() || port.toInt() in 1..65535)
}

/**
 * Where to ask for [places], which has to work like Nominatim, and for [trails], which has to work like Overpass. The
 * [spareTrails] are only asked if [trails] has too much to do.
 */
internal data class ServiceAddresses(
    val places: String = "https://nominatim.openstreetmap.org/search",
    val trails: String = "https://overpass.private.coffee/api/interpreter",
    val spareTrails: String = "https://overpass-api.de/api/interpreter",
)

/** Takes nothing but the addresses from the [text]. A missing or strange one leaves the usual service in place. */
internal fun parseAddresses(text: String, usual: ServiceAddresses = ServiceAddresses()): ServiceAddresses {
    val entries = parseProperties(text)
    fun address(key: String) = entries[key]?.trim()?.takeIf(::validAddress)
    return ServiceAddresses(
        places = address(PLACES_KEY) ?: usual.places,
        trails = address(TRAILS_KEY) ?: usual.trails,
        spareTrails = address(SPARE_TRAILS_KEY) ?: usual.spareTrails,
    )
}

/** Reads the file with the addresses. If that fails or takes too long, the usual services are used. */
internal suspend fun WebClient.findAddresses(): ServiceAddresses = try {
    withTimeoutOrNull(TIMEOUT) { parseAddresses(read(ADDRESS_FILE, maxBytes = MAX_BYTES)) } ?: ServiceAddresses()
} catch (_: IOException) {
    ServiceAddresses()
} catch (_: RouteException) {
    ServiceAddresses()
}
