package io.hildebrandt.slopscanner.route

import okio.Buffer
import okio.BufferedSink
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.Path
import okio.SYSTEM

private const val PARTS = 5_000

/** What build.py in the repository slopscanner-maps writes for one trail. The [gates] are the rules at single points. */
internal class PackedTrail(val points: List<Joint>, val rule: Int = 0, val gates: Map<Int, Int> = emptyMap())

/** A place in parts of a degree, at which other trails may be joined. */
internal class Joint(val x: Int, val y: Int, val isJoined: Boolean = false)

internal fun GeoPoint.toJoint(isJoined: Boolean = false) =
    Joint((longitude * PACKED_DEGREE).toInt(), (latitude * PACKED_DEGREE).toInt(), isJoined)

/** Writes a package for a test into a [file]. Every trail lies in the cell where it starts. */
internal fun writePackage(file: Path, names: Map<String, GeoPoint>, trails: List<PackedTrail>, rules: List<String> = listOf("{}")) {
    val cells = trails.groupBy { it.points.first().run { x.floorDiv(PARTS) to y.floorDiv(PARTS) } }
    val entries = mapOf(
        "date.txt" to "2026-12-27".encodeUtf8(),
        "names.txt" to names.entries.joinToString("") { (name, place) -> "$name\t${place.toJoint().y}\t${place.toJoint().x}\n" }.encodeUtf8(),
        "rules.jsonl" to rules.joinToString("") { "$it\n" }.encodeUtf8(),
    ) + cells.map { (cell, found) -> "trails/${cell.first}_${cell.second}" to pack(cell.first * PARTS, cell.second * PARTS, found) }
    FileSystem.SYSTEM.createDirectories(checkNotNull(file.parent))
    FileSystem.SYSTEM.write(file) { writeZip(entries) }
}

private fun pack(cornerX: Int, cornerY: Int, trails: List<PackedTrail>): ByteString = Buffer().apply {
    for (trail in trails) {
        writeNumber(trail.points.size)
        writeNumber(trail.rule)
        var last = Joint(cornerX, cornerY)
        for (point in trail.points) {
            writeNumber((point.x - last.x) * 2 + if (point.isJoined) 1 else 0)
            writeNumber(point.y - last.y)
            last = point
        }
        writeNumber(trail.gates.size)
        for ((index, rule) in trail.gates) {
            writeNumber(index)
            writeNumber(rule)
        }
    }
}.readByteString()

private fun Buffer.writeNumber(number: Int) {
    var rest = (number shl 1) xor (number shr 31)
    while (rest ushr 7 != 0) {
        writeByte(rest and 127 or 128)
        rest = rest ushr 7
    }
    writeByte(rest)
}

/** A ZIP file without compression, dates and checksums. */
private fun BufferedSink.writeZip(entries: Map<String, ByteString>) {
    val directory = Buffer()
    var offset = 0
    for ((name, content) in entries) {
        val sizes = Buffer().writeIntLe(0).writeIntLe(content.size).writeIntLe(content.size).writeShortLe(name.length).writeShortLe(0).snapshot()
        writeIntLe(0x04034b50).writeShortLe(20).writeShortLe(0).writeShortLe(0).writeIntLe(0).write(sizes).writeUtf8(name).write(content)
        directory.writeIntLe(0x02014b50).writeShortLe(20).writeShortLe(20).writeShortLe(0).writeShortLe(0).writeIntLe(0).write(sizes)
        directory.writeShortLe(0).writeShortLe(0).writeShortLe(0).writeIntLe(0).writeIntLe(offset).writeUtf8(name)
        offset += 30 + name.length + content.size
    }
    val size = directory.size.toInt()
    write(directory, directory.size)
    writeIntLe(0x06054b50).writeShortLe(0).writeShortLe(0).writeShortLe(entries.size).writeShortLe(entries.size)
    writeIntLe(size).writeIntLe(offset).writeShortLe(0)
}
