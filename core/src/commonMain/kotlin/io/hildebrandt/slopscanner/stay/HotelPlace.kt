package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.finding.MAP_SEARCH
import io.hildebrandt.slopscanner.route.GeoPoint
import io.hildebrandt.slopscanner.storage.parseProperties
import io.hildebrandt.slopscanner.storage.toProperties

private const val QUERY_KEY = "query"
private const val ADDRESS_KEY = "address"
private const val LATITUDE_KEY = "latitude"
private const val LONGITUDE_KEY = "longitude"

/**
 * Where a hotel is that the user wants to be reminded at. It was found for a [query], and its [address] shows if it is the
 * right one. Without an address, it is where the user was when they turned the reminder on, and the query may be empty.
 */
data class HotelPlace(val query: String, val address: String?, val point: GeoPoint) {
    /** Opens a map at this place. */
    val mapLink: String get() = "$MAP_SEARCH${point.latitude},${point.longitude}"
}

internal fun HotelPlace.toText(): String = listOfNotNull(
    QUERY_KEY to query,
    address?.let { ADDRESS_KEY to it },
    LATITUDE_KEY to point.latitude.toString(),
    LONGITUDE_KEY to point.longitude.toString(),
).toMap().toProperties()

/** Null if the [text] is damaged. */
internal fun parseHotelPlace(text: String): HotelPlace? {
    val entries = parseProperties(text)
    val point = GeoPoint(entries[LATITUDE_KEY]?.toDoubleOrNull() ?: return null, entries[LONGITUDE_KEY]?.toDoubleOrNull() ?: return null)
    return HotelPlace(entries[QUERY_KEY] ?: return null, entries[ADDRESS_KEY], point).takeIf { point.isValid }
}
