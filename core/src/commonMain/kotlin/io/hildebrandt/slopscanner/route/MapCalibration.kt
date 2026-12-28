package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner

/** A landmark on the photo, as shares of its width and height, and its known position on earth. */
data class MapAnchor(val photo: Corner, val point: GeoPoint) {
    val coordinates: String get() = "${point.latitude.decimalDegrees()}, ${point.longitude.decimalDegrees()}"
}

enum class CalibrationIssue { TOO_FEW, TOO_CLOSE, SCALE, INCONSISTENT }

/** Work on a copy so that cancelling also restores a previous alignment and its length estimate. */
data class CalibrationDraft(
    val anchors: List<MapAnchor>,
    val issue: CalibrationIssue?,
    val pending: Corner? = null,
    internal val editingIndex: Int? = null,
) {
    val editing: MapAnchor? get() = editingIndex?.let(anchors::getOrNull)
    val canApply: Boolean get() = pending == null && issue == null && anchors.size in 2..3
    val pendingNumber: Int get() = (editingIndex ?: anchors.size) + 1
}

internal data class MapCalibration(val position: Similarity?, val issue: CalibrationIssue?)

/** A short baseline magnifies a small tap error across the map. */
private const val MIN_SPAN = 0.08

/** A third landmark should agree with the farthest pair to within this share of their separation. */
private const val MAX_ERROR = 0.04

/** Known landmarks also work on detailed maps that show less than a meter per tracing pixel. */
private val GROUND_METERS_PER_PIXEL = 0.25..150.0

internal fun anchorsTooClose(first: Corner, second: Corner, width: Int, height: Int): Boolean =
    first.pixel(width, height).distanceTo(second.pixel(width, height)) < MIN_SPAN * maxOf(width, height)

private fun Corner.pixel(width: Int, height: Int) = Corner(x * width, y * height)

/**
 * Two landmarks fix the scale, the position and the direction of north. With three, check the remaining
 * landmark against the widest baseline before letting it influence the fit. Use the same pixel grid
 * as the traced line, because the shares of a rectangular photo have different scales on each axis.
 */
internal fun calibrate(anchors: List<MapAnchor>, width: Int, height: Int): MapCalibration {
    fun reject(issue: CalibrationIssue) = MapCalibration(null, issue)
    if (anchors.size < 2) return reject(CalibrationIssue.TOO_FEW)
    if (anchors.size > 3 || width <= 0 || height <= 0) return reject(CalibrationIssue.INCONSISTENT)
    for ((index, anchor) in anchors.withIndex()) {
        val photo = anchor.photo
        if (photo.x !in 0.0..1.0 || photo.y !in 0.0..1.0 || !anchor.point.isValid) return reject(CalibrationIssue.INCONSISTENT)
        for (i in 0 until index) {
            if (anchors[i].point == anchor.point || anchorsTooClose(anchors[i].photo, photo, width, height)) {
                return reject(CalibrationIssue.TOO_CLOSE)
            }
        }
    }

    val landmarks = anchors.map { Anchor(it.photo.pixel(width, height), it.point.toMap()) }
    if (landmarks.size == 3 && !agree(landmarks)) return reject(CalibrationIssue.INCONSISTENT)
    val position = fitSimilarity(landmarks)
    // Measure where the landmarks are known. With bad input the extrapolated center can be near a pole,
    // where Mercator would make even a continent look small enough for a hiking map.
    val groundScale = landmarks.sumOf { it.place.groundScale } / landmarks.size
    if (position.scale * groundScale !in GROUND_METERS_PER_PIXEL) return reject(CalibrationIssue.SCALE)
    return MapCalibration(position, null)
}

private fun agree(landmarks: List<Anchor>): Boolean {
    val (a, b, c) = landmarks
    val (start, end, other) = listOf(Triple(a, b, c), Triple(b, c, a), Triple(c, a, b))
        .maxBy { (first, second) -> first.pixel.distanceTo(second.pixel) }
    val position = fitSimilarity(listOf(start, end))
    val tolerance = maxOf(4.0, MAX_ERROR * start.pixel.distanceTo(end.pixel))
    return position.toPhoto(other.place).distanceTo(other.pixel) <= tolerance
}

private val BLANKS = Regex("""[\s\p{Zs}]+""")
private val DEGREES = Regex("""([NSEW]?) ?([+-]?)([0-9]{1,3}(?:[.,][0-9]+)?) ?[°º]? ?([NSEW]?)""")
private val SEPARATOR = Regex(""";|, | ,?""")

private fun String.normalized() = trim().replace(BLANKS, " ").uppercase().replace('−', '-')

/** Reads two decimal degrees. A sign, if given, has to agree with the direction. */
fun parseMapPoint(latitude: String, longitude: String): GeoPoint? {
    val lat = latitude.degrees("N", "S") ?: return null
    val lon = longitude.degrees("E", "W") ?: return null
    return GeoPoint(lat, lon).takeIf { it.isValid }
}

private fun String.degrees(positive: String, negative: String): Double? {
    if (length > 64) return null
    val (prefix, sign, number, suffix) = DEGREES.matchEntire(normalized())?.destructured ?: return null
    val value = number.replace(',', '.').toDoubleOrNull() ?: return null
    return when (prefix + suffix) {
        "" -> if (sign == "-") -value else value
        positive -> value.takeUnless { sign == "-" }
        negative -> (-value).takeUnless { sign == "+" }
        else -> null
    }
}

/** Reads a pasted latitude and longitude. With decimal commas, separate them by a space or semicolon. */
fun parseMapCoordinates(text: String): GeoPoint? {
    if (text.length > 128) return null
    val pair = text.normalized()
    // Spaces can also stand between a number and its direction. Only accept two complete coordinates.
    for (separator in SEPARATOR.findAll(pair)) {
        val latitude = pair.substring(0, separator.range.first)
        val longitude = pair.substring(separator.range.last + 1)
        parseMapPoint(latitude, longitude)?.let { return it }
    }
    // "47.5,8.5" is unambiguous. "47,8" in a German or Spanish field might be a single latitude.
    if (pair.count { it == ',' } != 1 || DEGREES.matches(pair)) return null
    return parseMapPoint(pair.substringBefore(','), pair.substringAfter(','))
}
