package io.hildebrandt.slopscanner.route

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.BufferedSource
import okio.FileSystem
import okio.Path.Companion.toPath

/** The size of the area in which the names of a package are found to [locate] a map, in square meters. It is smaller than most countries because names stand close together in valleys. */
internal const val PACKAGE_AREA = 1e10

/** One of so many letters may be misread, but never more than [MAX_MISTAKES]. */
private const val LETTERS_PER_MISTAKE = 5
private const val MAX_MISTAKES = 2

/** Names with more places tell little about the region, but take a long time. */
private const val MAX_PLACES = 40

private val NAMES_FILE = "names.txt".toPath()

/** A folded [name] and everything that is called so. */
private class PackedName(val name: String, val places: List<GeoPoint>)

/** Finds names in the [entries] of a [RoutePackage], also if the text recognition has misread a few letters. */
internal class PackedPlaces(entries: FileSystem) : PlaceSearch {
    private val names by lazy { entries.read(NAMES_FILE) { readNames() } }

    /** The most similar names come first. */
    override suspend fun find(name: String): List<GeoPoint> = withContext(Dispatchers.Default) {
        val wanted = foldName(name)
        val limit = minOf(wanted.length / LETTERS_PER_MISTAKE, MAX_MISTAKES)
        names.map { it to editDistance(wanted, it.name, limit) }
            .filter { (_, mistakes) -> mistakes <= limit }
            .sortedBy { (_, mistakes) -> mistakes }
            .flatMap { (found) -> found.places }
            .take(MAX_PLACES)
    }
}

/** Every line is a name with the latitudes and longitudes of its places. Names without a letter that is known are left out. */
private fun BufferedSource.readNames(): List<PackedName> = generateSequence { readUtf8Line() }.map { line ->
    val parts = line.split('\t')
    PackedName(foldName(parts.first()), parts.drop(1).map(String::toInt).chunked(2) { (y, x) -> packedPoint(x, y) })
}.filter { it.name.isNotEmpty() }.toList()
