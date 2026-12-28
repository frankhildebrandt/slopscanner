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

/** More than there are positions of this size around the earth, so that every position has its own number. */
private const val COLUMNS = 100_000_000L

private val RULES_FILE = "rules.jsonl".toPath()

/** Reads trails out of the [entries] of a [RoutePackage]. They are cut into square cells, so that only a few have to be read. */
internal class PackedTrails(private val entries: FileSystem) : TrailSource {
    private val rules by lazy { entries.read(RULES_FILE) { readRules() } }

    override suspend fun findTrails(area: Area): List<Trail<GeoPoint>> = withContext(Dispatchers.IO) {
        area.checkSize()
        val columns = cellAt(area.west)..cellAt(area.east)
        val rows = cellAt(area.south)..cellAt(area.north)
        val single = generateSequence(-1L) { it - 1 }.iterator()
        columns.flatMap { x -> rows.flatMap { y -> readCell(x, y, single) } }
    }

    private fun readCell(x: Int, y: Int, single: Iterator<Long>): List<Trail<GeoPoint>> {
        val cell = "trails/${x}_$y".toPath().takeIf(entries::exists) ?: return emptyList()
        return entries.read(cell) { buildList { while (!exhausted()) add(readTrail(x * CELL, y * CELL, single)) } }
    }

    /**
     * The first point is told as seen from the corner of the cell, every other one from the point before. Trails are only
     * joined at points that say so. All others get a number of their own from [single], so that a bridge is no junction.
     */
    private fun BufferedSource.readTrail(cornerX: Int, cornerY: Int, single: Iterator<Long>): Trail<GeoPoint> {
        val count = readNumber()
        val rule = rules[readNumber()]
        val nodes = ArrayList<Long>(count)
        var x = cornerX
        var y = cornerY
        val points = List(count) {
            val step = readNumber()
            x += step shr 1
            y += readNumber()
            nodes += if (step and 1 == 1) y * COLUMNS + x else single.next()
            packedPoint(x, y)
        }
        val gates = List(readNumber()) { nodes[readNumber()] to rules[readNumber()].info }
        return Trail(points, nodes, rule.info, rule.reverse, gates.filter { (_, info) -> info.access != null }.toMap())
    }
}

/** What a set of tags means for walking a trail in both directions. */
private class Rule(tags: TrailTags) {
    val info = tags.info()
    val reverse = tags.reverseInfo(info)
}

private fun BufferedSource.readRules(): List<Rule> =
    generateSequence { readUtf8Line() }.map { Rule(tolerantJson.decodeFromString<TrailTags>(it)) }.toList()

private fun cellAt(degrees: Double) = floor(degrees * PACKED_DEGREE / CELL).toInt()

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
