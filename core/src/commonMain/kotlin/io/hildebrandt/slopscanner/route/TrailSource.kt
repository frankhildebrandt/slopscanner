package io.hildebrandt.slopscanner.route

import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor

private const val MAX_BYTES = 12_000_000

/** A larger map has more trails than a phone or a public server can cope with, in square kilometers. */
private const val MAX_SIZE = 900.0
private const val KILOMETERS_PER_DEGREE = 111.2

/** Parts of a degree in a question, which are about 100 meters. More would tell more than necessary. */
private const val PARTS_PER_DEGREE = 1_000

private const val WALKABLE =
    "path|footway|track|bridleway|steps|pedestrian|cycleway|unclassified|service|residential|living_street|tertiary|secondary|road|via_ferrata"

/** Knows where one can walk. */
internal interface TrailSource {
    /** Returns all trails in an [area] as lines. */
    suspend fun findTrails(area: Area): List<List<GeoPoint>>
}

/** Asks Overpass at this [address] for the paths and small roads of OpenStreetMap. If it has too much to do, the [spare] one is asked. */
internal class OverpassTrails(private val web: WebClient, private val address: String, private val spare: String) : TrailSource {
    override suspend fun findTrails(area: Area): List<List<GeoPoint>> {
        area.checkSize()
        val box = listOf(area.south.roundedDown(), area.west.roundedDown(), area.north.roundedUp(), area.east.roundedUp()).joinToString(",")
        val query = "[out:json][timeout:40][maxsize:134217728];way[\"highway\"~\"^($WALKABLE)$\"]($box);out ids geom;"
        return try {
            ask(address, query)
        } catch (e: RouteException) {
            if (e.failure == RouteFailure.BUSY) ask(spare, query) else throw e
        }
    }

    private suspend fun ask(address: String, query: String) = parseTrails(web.read(address, "data=" + query.urlEncoded(), MAX_BYTES))
}

private fun Double.roundedDown() = floor(this * PARTS_PER_DEGREE) / PARTS_PER_DEGREE

private fun Double.roundedUp() = ceil(this * PARTS_PER_DEGREE) / PARTS_PER_DEGREE

/** Fails if there are more trails than can be handled. */
internal fun Area.checkSize() {
    if (size > MAX_SIZE) throw RouteException(RouteFailure.TOO_LARGE)
}

private val Area.size: Double
    get() = (north - south) * (east - west) * cos((north + south) / 2 * PI / 180) * KILOMETERS_PER_DEGREE * KILOMETERS_PER_DEGREE

/** The [remark] tells that the server has given up in the middle. */
@Serializable
private class TrailAnswer(val elements: List<Trail>, val remark: String? = null)

@Serializable
private class Trail(val geometry: List<TrailPoint?> = emptyList())

@Serializable
private class TrailPoint(val lat: Double = Double.NaN, val lon: Double = Double.NaN)

/** Leaves out what has no position. Fails if the answer is something else or not complete. */
internal fun parseTrails(answer: String): List<List<GeoPoint>> {
    val trails = parse { tolerantJson.decodeFromString<TrailAnswer>(answer) }
    if (trails.remark != null) throw RouteException(RouteFailure.BUSY)
    return trails.elements.map { trail ->
        trail.geometry.mapNotNull { point -> point?.let { GeoPoint(it.lat, it.lon) } }.filter { it.isValid }
    }.filter { it.size > 1 }
}
