package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.finding.findEmails
import io.hildebrandt.slopscanner.finding.findPhones
import io.hildebrandt.slopscanner.finding.findWebsites
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.enclosing
import kotlin.math.abs
import kotlin.math.hypot

/** Points, arrows and the like that are printed next to a name. */
private val SIGNS = Regex("""[•·●○▲△*|/\\→←<>()\[\]]""")

/** The height of a summit or a hut. */
private val HEIGHT = Regex("""(?<!\p{L})\d[\d.,' ]* ?m?(?!\p{L})""")

/** The letter of a station on the route, before or after the name. */
private val STATION = Regex("""^\p{L}\s+|\s+\p{L}$""")
private val SPACES = Regex("""\s+""")

private val PLACE_NAME = Regex("""\p{L}[\p{L}'’. -]*\p{L}\.?""")
private val NAME_LENGTH = 4..40
private const val MAX_WORDS = 5

/** More names take longer and hardly make the result better. */
private const val MAX_NAMES = 20

/** Two lines belong to one name if they are not further apart than this, in line heights, and about centered. */
private const val MAX_LINE_DISTANCE = 2
private const val MAX_LINE_SHIFT = 0.5

/** A name on a map and where it is printed. */
internal class MapLabel(val name: String, val box: Box) {
    val middle: Corner get() = Corner((box.left + box.right) / 2.0, (box.top + box.bottom) / 2.0)

    /** How many pixels the [place] is away from the name. */
    fun distanceTo(place: Corner): Double =
        hypot(maxOf(box.left - place.x, place.x - box.right, 0.0), maxOf(box.top - place.y, place.y - box.bottom, 0.0))
}

/**
 * Everything on a map that looks like the name of a place, with the ones next to the [line] first. A name can be printed
 * in two lines, so such pairs follow at the end. The [toMap] function tells where something that was read is on the map of the line.
 */
internal fun findLabels(reading: PageReading, line: List<Corner>, toMap: (Box) -> Box): List<MapLabel> {
    val labels = reading.blocks.flatten().mapNotNull { text ->
        val box = text.words.map { it.box }.enclosing()
        val name = placeName(text.text)
        if (box == null || name == null) null else MapLabel(name, toMap(box))
    }
    val nearest = labels.nearestTo(line).distinctBy { it.name.lowercase() }.take(MAX_NAMES)
    // Two lines of one name do not give us a third independent landmark.
    if (nearest.size < MIN_NAMES || nearest.size == MAX_NAMES) return nearest
    // The same first line can belong to different names in different places.
    val pairs = labels.flatMap { upper -> labels.filter { it.continues(upper) }.mapNotNull { upper.joinedWith(it) } }
    return (nearest + pairs.nearestTo(line)).distinctBy { it.name.lowercase() }.take(MAX_NAMES)
}

private fun List<MapLabel>.nearestTo(line: List<Corner>) =
    map { it to line.minOf(it::distanceTo) }.sortedBy { it.second }.map { it.first }

/** Takes a name out of a line of text. Null if it is something else, which is nobody else's business. */
internal fun placeName(text: String): String? {
    if (findEmails(text).isNotEmpty() || findWebsites(text).isNotEmpty() || findPhones(text).isNotEmpty()) return null
    val name = text.replace(SIGNS, " ").replace(HEIGHT, " ").trim().replace(STATION, "").trim(' ', '.', '-', '\'', '’').replace(SPACES, " ")
    val words = name.split(' ')
    val isName = PLACE_NAME.matches(name) && name.length in NAME_LENGTH && words.size <= MAX_WORDS && words.any { it.first().isUpperCase() }
    return name.takeIf { isName }
}

private fun MapLabel.continues(upper: MapLabel): Boolean {
    val distance = middle.y - upper.middle.y
    val shift = abs(middle.x - upper.middle.x)
    return distance > 0 && distance < MAX_LINE_DISTANCE * upper.box.height && shift < MAX_LINE_SHIFT * maxOf(box.width, upper.box.width)
}

private fun MapLabel.joinedWith(lower: MapLabel): MapLabel? =
    placeName("$name ${lower.name}")?.let { MapLabel(it, checkNotNull(listOf(box, lower.box).enclosing())) }
