package io.hildebrandt.slopscanner.route

import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import okio.openZip

/** All positions in a package are whole numbers, in parts of a degree. */
internal const val PACKED_DEGREE = 100_000

/** The names of a package are found in an area of this size, in square meters. It is smaller than most countries because names stand close together in valleys. */
internal const val PACKAGE_AREA = 1e10

private val DATE_FILE = "date.txt".toPath()

internal fun packedPoint(x: Int, y: Int) = GeoPoint(y.toDouble() / PACKED_DEGREE, x.toDouble() / PACKED_DEGREE)

/**
 * The names and trails of a country, made by build.py in the repository slopscanner-maps. Nothing leaves the device when
 * it is used. Creating it fails with an [IOException] if the [entries] are something else.
 */
internal class RoutePackage(entries: FileSystem) : RouteSource, TrailSource by PackedTrails(entries) {
    private val places = PackedPlaces(entries)
    override val size = PACKAGE_AREA
    override val date = entries.read(DATE_FILE) { readUtf8() }

    constructor(file: Path) : this(FileSystem.SYSTEM.openZip(file))

    override suspend fun findPlaces(name: String) = places.find(name)
}
