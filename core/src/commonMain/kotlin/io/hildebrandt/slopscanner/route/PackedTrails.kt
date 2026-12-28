package io.hildebrandt.slopscanner.route

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.BufferedSource
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlin.math.floor

/** The width and height of a cell, in parts of a degree. */
private const val CELL = 5_000

/** Reads trails out of the [entries] of a [RoutePackage]. They are cut into square cells, so that only a few have to be read. */
internal class PackedTrails(private val entries: FileSystem) : TrailSource {
    override suspend fun findTrails(area: Area): List<Trail<GeoPoint>> = withContext(Dispatchers.IO) {
        area.checkSize()
        val columns = cellAt(area.west)..cellAt(area.east)
        val rows = cellAt(area.south)..cellAt(area.north)
        columns.flatMap { x -> rows.flatMap { y -> readCell(x, y) } }
    }

    private fun readCell(x: Int, y: Int): List<Trail<GeoPoint>> {
        val cell = "trails/${x}_$y".toPath().takeIf(entries::exists) ?: return emptyList()
        return entries.read(cell) { buildList { while (!exhausted()) add(Trail(readTrail(x * CELL, y * CELL))) } }
    }
}

private fun cellAt(degrees: Double) = floor(degrees * PACKED_DEGREE / CELL).toInt()

/** The first point is told as seen from the corner of the cell, every other one from the point before. */
private fun BufferedSource.readTrail(cornerX: Int, cornerY: Int): List<GeoPoint> {
    var x = cornerX
    var y = cornerY
    return List(readNumber()) {
        x += readNumber()
        y += readNumber()
        packedPoint(x, y)
    }
}

/** Seven bits per byte, the lowest first. The last bit of the number is its sign. */
private fun BufferedSource.readNumber(): Int {
    var bits = 0
    var shift = 0
    do {
        val byte = readByte().toInt()
        bits = bits or ((byte and 0x7F) shl shift)
        shift += 7
    } while (byte < 0)
    return (bits ushr 1) xor -(bits and 1)
}
