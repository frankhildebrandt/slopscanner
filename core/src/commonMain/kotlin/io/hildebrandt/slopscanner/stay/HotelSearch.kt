package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.route.AnswerCache
import io.hildebrandt.slopscanner.route.NominatimSearch
import io.hildebrandt.slopscanner.route.Pace
import io.hildebrandt.slopscanner.route.RouteException
import io.hildebrandt.slopscanner.route.RouteFailure
import io.hildebrandt.slopscanner.route.SEARCH_PAUSE
import io.hildebrandt.slopscanner.route.WebClient
import io.hildebrandt.slopscanner.route.findAddresses
import okio.Path

/** Finds out where on earth a hotel is. Only what the user is looking for is sent, never a PIN or anything else from the card. */
internal class HotelSearch(private val web: WebClient, answers: Path) {
    private val cache = AnswerCache(answers)
    private val pace = Pace(SEARCH_PAUSE)

    /** The [query] is a name with a city or an address. Fails with a [RouteException] or an [okio.IOException]. */
    suspend fun find(query: String): HotelPlace {
        val search = NominatimSearch(web, web.findAddresses().places, cache, pace)
        val place = search.findBest(query) ?: throw RouteException(RouteFailure.NOT_FOUND)
        return HotelPlace(query, place.name, place.point)
    }
}
