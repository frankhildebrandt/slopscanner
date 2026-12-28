package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.abs
import kotlin.math.ln

/** How many pixels a place may be away from its name. */
private const val REACH = 60.0

/** Two names tell the scale only if they are not too close to each other, in pixels. */
private const val MIN_DISTANCE = 120.0

/** How far north may be turned away from the top of the photo, in degrees. */
private const val MAX_TURN = 15.0

/** The scales of hiking maps, in meters on the ground per pixel. */
private val SCALES = 1.0..150.0

/** From this distance on, two results are about different regions, in meters. */
private const val OTHER_REGION = 20_000.0

/** Automatic alignment needs a third name to check the pair that placed the map. */
internal const val MIN_NAMES = 3

/** How much more the names have to tell than they would by chance and than they do about the next best region. One more is about three times as sure. */
private const val MIN_CERTAINTY = 5.0

/** The size of the area in which names on the whole earth are found, in square meters. It is smaller than the earth because names stand close together where people live. */
internal const val WORLD_AREA = 1e12

/** A name on the map and all places on earth that are called so. */
internal class NamedPlaces(val label: MapLabel, places: List<GeoPoint>) {
    val places: List<Corner> = places.map { it.toMap() }
}

/** A name that has one of its places next to it. The less likely that is by chance, the more [evidence] it is. */
private class Hit(val label: MapLabel, val place: Corner, val evidence: Double)

/**
 * Finds out where a map lies on earth. Two names with a place for each tell where all others have to be, so every such
 * pair is tried. The one wins for which it is the least likely that the other names have their places next to them only
 * by chance. The places come from an [area] of this size. Returns null if chance or another region explains the names nearly as well.
 */
internal fun locate(names: List<NamedPlaces>, area: Double = WORLD_AREA): Similarity? {
    val known = names.filter { it.places.isNotEmpty() }
    if (known.size < MIN_NAMES) return null
    val guesses = known.flatMapIndexed { index, first -> known.drop(index + 1).flatMap { guess(first, it) } }
    val scored = guesses.map { it to known.hits(it, area).evidence() }
    val (best, score) = scored.maxByOrNull { it.second } ?: return null
    val middle = known.map { it.label.middle }.reduce(Corner::plus) * (1.0 / known.size)
    val here = best.toMap(middle)
    val nextScore = scored.filter { (guess) -> guess.toMap(middle).distanceTo(here) > OTHER_REGION }.maxOfOrNull { it.second } ?: 0.0
    val certainty = score - maxOf(nextScore, ln(guesses.size.toDouble()))
    return if (certainty < MIN_CERTAINTY) null else refine(best, known.hits(best, area))
}

private fun guess(first: NamedPlaces, second: NamedPlaces): List<Similarity> {
    val from = first.label.middle
    val to = second.label.middle
    if (from.distanceTo(to) < MIN_DISTANCE) return emptyList()
    return first.places.flatMap { start ->
        second.places.mapNotNull { end ->
            val scale = start.distanceTo(end) / from.distanceTo(to) * start.groundScale
            if (scale !in SCALES) null
            else fitSimilarity(listOf(Anchor(from, start), Anchor(to, end))).takeIf { abs(it.angle) < MAX_TURN }
        }
    }
}

/** All names with a place next to them. A place counts only once, even if several names are similar to its own. */
private fun List<NamedPlaces>.hits(position: Similarity, area: Double): List<Hit> =
    mapNotNull { it.hit(position, area) }.sortedByDescending { it.evidence }.distinctBy { it.place }

/** A name tells more if it has fewer places, and if the nearest one is so close that there is little room for others. */
private fun NamedPlaces.hit(position: Similarity, area: Double): Hit? {
    val place = places.minBy { label.distanceTo(position.toPhoto(it)) }
    val distance = label.distanceTo(position.toPhoto(place))
    if (distance > REACH) return null
    val pixel = position.scale * place.groundScale
    val room = (label.box.width + 2 * distance) * (label.box.height + 2 * distance) * pixel * pixel
    return Hit(label, place, maxOf(ln(area / (room * places.size)), 0.0))
}

/** Any two names agree about some region, so the two best hits do not count. */
private fun List<Hit>.evidence(): Double = drop(2).sumOf { it.evidence }

private const val PASSES = 6

/** A place pulls at the nearest edge of its name and a little at the middle of it. */
private const val EDGE_WEIGHT = 0.8
private const val USUAL_DISTANCE = 6.0

/** Fits all names together instead of only two of them. */
private fun refine(guess: Similarity, hits: List<Hit>): Similarity = (1..PASSES).fold(guess) { position, _ ->
    fitSimilarity(hits.map { hit ->
        val seen = position.toPhoto(hit.place)
        val box = hit.label.box
        val edge = Corner(seen.x.coerceIn(box.left.toDouble(), box.right.toDouble()), seen.y.coerceIn(box.top.toDouble(), box.bottom.toDouble()))
        val target = edge * EDGE_WEIGHT + hit.label.middle * (1 - EDGE_WEIGHT)
        Anchor(target, hit.place, weight = 1 / maxOf(target.distanceTo(seen), USUAL_DISTANCE))
    })
}
