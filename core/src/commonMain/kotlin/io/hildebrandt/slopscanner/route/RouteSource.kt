package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.document.today

/** Knows places by their names and the trails between them. */
internal interface RouteSource : TrailSource {
    /** The size of the area in which the places are found, in square meters. */
    val size: Double

    /** Up to which day the data reaches, like 2026-12-27. */
    val date: String

    /** Returns the places with this [name]. Some sources also return places whose name is only similar. */
    suspend fun findPlaces(name: String): List<GeoPoint>
}

/** Asks the services at these [addresses]. */
internal class OnlineSource(
    private val web: WebClient,
    private val addresses: ServiceAddresses,
    private val places: NominatimSearch,
) : RouteSource, TrailSource by OverpassTrails(web, addresses.trails, addresses.spareTrails) {
    override val size = WORLD_AREA
    override val date get() = today().toString()

    override suspend fun findPlaces(name: String) = places.find(web, addresses.places, name).map { it.point }
}
