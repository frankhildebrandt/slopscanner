package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.abs

/** How many pixels a place may be away from its name. */
private const val REACH = 22.0

/** Two names tell the scale only if they are not too close to each other, in pixels. */
private const val MIN_DISTANCE = 120.0

/** How far north may be turned away from the top of the photo, in degrees. */
private const val MAX_TURN = 15.0

/** The scales of hiking maps, in meters on the ground per pixel. */
private val SCALES = 1.0..150.0

/** From this distance on, two results are about different regions, in meters. */
private const val OTHER_REGION = 20_000.0

/** So many names have to agree, because two always do. The next best region must not be nearly as good. */
internal const val MIN_NAMES = 3
private const val MIN_LEAD = 1.2

/** A name on the map and all places on earth that are called so. */
internal class NamedPlaces(val label: MapLabel, places: List<GeoPoint>) {
    val places: List<Corner> = places.map { it.toMap() }
}

/** A name that has one of its places next to it. */
private class Hit(val label: MapLabel, val place: Corner)

/**
 * Finds out where a map lies on earth. Two names with a place for each tell where all others have to be, so every such
 * pair is tried. The one wins that puts the most names next to a place that is really called so. Returns null if too
 * few names agree or if the map could just as well lie somewhere else.
 */
internal fun locate(names: List<NamedPlaces>): Similarity? {
    val known = names.filter { it.places.isNotEmpty() }
    if (known.size < MIN_NAMES) return null
    val guesses = known.flatMapIndexed { index, first -> known.drop(index + 1).flatMap { guess(first, it) } }
    val scored = guesses.map { it to known.score(it) }
    val (best, score) = scored.maxByOrNull { it.second } ?: return null
    val hits = known.hits(best)
    if (hits.distinctBy { it.place }.size < MIN_NAMES) return null
    val middle = known.map { it.label.middle }.reduce(Corner::plus) * (1.0 / known.size)
    val here = best.toMap(middle)
    val nextScore = scored.filter { (guess) -> guess.toMap(middle).distanceTo(here) > OTHER_REGION }.maxOfOrNull { it.second } ?: 0.0
    return if (score < MIN_LEAD * nextScore) null else refine(best, hits)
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

/** Every name counts at most 1, and less the further its place is away. */
private fun List<NamedPlaces>.score(guess: Similarity): Double = sumOf { name ->
    maxOf(1 - name.places.minOf { name.label.distanceTo(guess.toPhoto(it)) } / REACH, 0.0)
}

private fun List<NamedPlaces>.hits(position: Similarity): List<Hit> = mapNotNull { name ->
    val place = name.places.minBy { name.label.distanceTo(position.toPhoto(it)) }
    Hit(name.label, place).takeIf { name.label.distanceTo(position.toPhoto(place)) < REACH }
}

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
