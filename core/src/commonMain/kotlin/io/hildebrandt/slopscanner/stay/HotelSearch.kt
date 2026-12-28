package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.finding.PinNumbers
import io.hildebrandt.slopscanner.finding.containsLabelledPin
import io.hildebrandt.slopscanner.route.NominatimSearch
import io.hildebrandt.slopscanner.route.RouteException
import io.hildebrandt.slopscanner.route.RouteFailure
import io.hildebrandt.slopscanner.route.WebClient
import io.hildebrandt.slopscanner.route.findAddresses

/** Finds out where on earth a hotel is. Only what the user is looking for is sent, never a PIN or anything else from the card. */
internal class HotelSearch(private val web: WebClient, private val places: NominatimSearch) {
    /** Returns null before any request if the [query] contains a labelled PIN or one of the card's [pins]. */
    suspend fun find(query: String, pins: PinNumbers): HotelPlace? {
        if (pins.contains(query) || query.containsLabelledPin()) return null
        val place = places.find(web, web.findAddresses().places, query).firstOrNull() ?: throw RouteException(RouteFailure.NOT_FOUND)
        return HotelPlace(query, place.name, place.point)
    }
}
