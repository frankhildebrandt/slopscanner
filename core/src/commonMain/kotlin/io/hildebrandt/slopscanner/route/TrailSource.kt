package io.hildebrandt.slopscanner.route

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.abs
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

/** One continuous part of a way. [reverse] is absent when walking it backwards has the same restrictions.
 * [notices] apply at a specific OSM node, not to the whole way or other ways passing over it. */
internal data class Trail<T>(
    val points: List<T>,
    val nodes: List<Long?> = emptyList(),
    val info: TrailInfo = TrailInfo(),
    val reverse: TrailInfo? = null,
    val notices: Map<Long, TrailInfo> = emptyMap(),
)

/** Knows where one can walk. */
internal interface TrailSource {
    /** Returns all trails in an [area] as lines. */
    suspend fun findTrails(area: Area): List<Trail<GeoPoint>>
}

/** Asks Overpass at this [address] for the paths and small roads of OpenStreetMap. If it has too much to do, the [spare] one is asked. */
internal class OverpassTrails(private val web: WebClient, private val address: String, private val spare: String) : TrailSource {
    override suspend fun findTrails(area: Area): List<Trail<GeoPoint>> {
        area.checkSize()
        val box = listOf(area.south.roundedDown(), area.west.roundedDown(), area.north.roundedUp(), area.east.roundedUp()).joinToString(",")
        // Keep restrictions as evidence on the photographed route. Only ask for construction of relevant ways.
        val query = """
            [out:json][timeout:40][maxsize:134217728];
            (
                way["highway"~"^($WALKABLE)$"]($box);
                way["highway"="construction"]["construction"~"^($WALKABLE)$"]($box);
            )->.trails;
            .trails out body geom($box);
            node(w.trails)($box)[~"^(barrier|foot|access|foot:conditional|access:conditional)$"~"."];
            out tags;
        """.trimIndent()
        return try {
            ask(address, query)
        } catch (e: RouteException) {
            if (e.failure == RouteFailure.BUSY && spare != address) ask(spare, query) else throw e
        }
    }

    private suspend fun ask(address: String, query: String): List<Trail<GeoPoint>> {
        val answer = web.read(address, "data=" + query.urlEncoded(), MAX_BYTES)
        return withContext(Dispatchers.Default) { parseTrails(answer) }
    }
}

private fun Double.roundedDown() = floor(this * PARTS_PER_DEGREE) / PARTS_PER_DEGREE

private fun Double.roundedUp() = ceil(this * PARTS_PER_DEGREE) / PARTS_PER_DEGREE

/** Fails if the area is no part of the earth or has more trails than can be handled. */
internal fun Area.checkSize() {
    if (!GeoPoint(south, west).isValid || !GeoPoint(north, east).isValid || south >= north || west >= east || size > MAX_SIZE) {
        throw RouteException(RouteFailure.TOO_LARGE)
    }
}

private val Area.size: Double
    get() = (north - south) * (east - west) * cos((north + south) / 2 * PI / 180) * KILOMETERS_PER_DEGREE * KILOMETERS_PER_DEGREE

/** The [remark] tells that the server has given up in the middle. */
@Serializable
private class TrailAnswer(val elements: List<Element>, val remark: String? = null)

@Serializable
private class Element(
    val type: String = "way",
    val id: Long? = null,
    val geometry: List<TrailPoint?> = emptyList(),
    val nodes: List<Long?> = emptyList(),
    val tags: TrailTags = TrailTags(),
)

@Serializable
private class TrailPoint(val lat: Double = Double.NaN, val lon: Double = Double.NaN)

/** A missing position breaks the trail, for example where a way leaves the requested area and returns. */
internal fun parseTrails(answer: String): List<Trail<GeoPoint>> {
    val trails = parse { tolerantJson.decodeFromString<TrailAnswer>(answer) }
    if (trails.remark != null) throw RouteException(RouteFailure.BUSY)
    // Overpass may return the nodes after their ways. Use their IDs even at coincident coordinates.
    val notices = buildMap {
        for (node in trails.elements) {
            if (node.type != "node" || node.id == null) continue
            val info = node.tags.info()
            if (info.access != null) put(node.id, info)
        }
    }
    return buildList {
        for (way in trails.elements) {
            if (way.type != "way") continue
            val nodes = way.nodes.takeIf { it.size == way.geometry.size }
            val info = way.tags.info()
            val reverse = way.tags.reverseInfo(info)
            var part = mutableListOf<GeoPoint>()
            fun finish(end: Int) {
                if (part.size > 1) {
                    val ids = nodes?.subList(end - part.size, end).orEmpty()
                    val local = if (notices.isEmpty()) emptyMap() else buildMap {
                        for (id in ids) if (id != null) notices[id]?.let { put(id, it) }
                    }
                    add(Trail(part, ids, info, reverse, local))
                }
                part = mutableListOf()
            }
            way.geometry.forEachIndexed { index, point ->
                val place = point?.let { GeoPoint(it.lat, it.lon) }
                if (place != null && place.isValid) {
                    // A clipped way can still include its next node outside the box. Never interpolate
                    // a short crossing of the date line as a path all the way around the planet.
                    if (part.isNotEmpty() && abs(place.longitude - part.last().longitude) > 180) finish(index)
                    part += place
                } else if (part.isNotEmpty()) finish(index)
            }
            finish(way.geometry.size)
        }
    }
}
