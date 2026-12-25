package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.tan

private const val EARTH_RADIUS = 6_378_137.0
private const val RADIANS = PI / 180

/** Beyond this latitude a web map ends. */
private const val MAX_LATITUDE = 85.0

/** A place on earth in degrees. */
data class GeoPoint(val latitude: Double, val longitude: Double) {
    val isValid: Boolean get() = latitude in -MAX_LATITUDE..MAX_LATITUDE && longitude in -180.0..180.0
}

/** A part of the earth in degrees. */
data class Area(val south: Double, val west: Double, val north: Double, val east: Double)

/** The place on a flat map in meters, where angles are as on the ground. The further from the equator, the larger everything gets. */
internal fun GeoPoint.toMap() =
    Corner(EARTH_RADIUS * longitude * RADIANS, EARTH_RADIUS * ln(tan(PI / 4 + latitude * RADIANS / 2)))

internal fun Corner.toGeo() = GeoPoint((2 * atan(exp(y / EARTH_RADIUS)) - PI / 2) / RADIANS, x / EARTH_RADIUS / RADIANS)

/** How many meters on the ground one meter on the flat map is at this place. */
internal val Corner.groundScale: Double get() = 1 / cosh(y / EARTH_RADIUS)
