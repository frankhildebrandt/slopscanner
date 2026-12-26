package io.hildebrandt.slopscanner.route

import okio.FileSystem
import okio.Path
import okio.SYSTEM
import okio.openZip

/** All positions in a package are whole numbers, in parts of a degree. */
internal const val PACKED_DEGREE = 100_000

internal fun packedPoint(x: Int, y: Int) = GeoPoint(y.toDouble() / PACKED_DEGREE, x.toDouble() / PACKED_DEGREE)

/** The names and trails of a country in one ZIP [file], made by build.py in the repository slopscanner-maps. Nothing leaves the device when it is used. */
internal class RoutePackage(file: Path) {
    private val entries = FileSystem.SYSTEM.openZip(file)
    val places: PlaceSearch = PackedPlaces(entries)
    val trails: TrailSource = PackedTrails(entries)
}
