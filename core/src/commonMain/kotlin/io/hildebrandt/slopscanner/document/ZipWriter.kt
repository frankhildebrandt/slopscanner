package io.hildebrandt.slopscanner.document

import okio.Buffer

private const val LOCAL_HEADER = 0x04034b50
private const val DIRECTORY_HEADER = 0x02014b50
private const val END_HEADER = 0x06054b50
private const val VERSION = 20

/** The names are encoded as UTF-8. */
private const val FLAGS = 0x0800
private const val STORED = 0

/** The first of January 1980, because a zip file does not know any earlier date. */
private const val DATE = 0x21

private const val CRC_POLYNOMIAL = 0xEDB88320.toInt()
private val crcTable = IntArray(256) { byte ->
    (0 until 8).fold(byte) { crc, _ -> if (crc and 1 == 1) crc ushr 1 xor CRC_POLYNOMIAL else crc ushr 1 }
}

/** Packs files into a zip archive. They are not compressed, because the parts of a document are small. */
internal class ZipWriter {
    private val output = Buffer()
    private val directory = Buffer()
    private var count = 0

    fun add(path: String, content: String) {
        val name = path.encodeToByteArray()
        val bytes = content.encodeToByteArray()
        val offset = output.size.toInt()
        output.writeIntLe(LOCAL_HEADER)
        output.writeEntry(name, bytes)
        output.write(name).write(bytes)
        directory.writeIntLe(DIRECTORY_HEADER).writeShortLe(VERSION)
        directory.writeEntry(name, bytes)
        directory.write(ByteArray(10)).writeIntLe(offset).write(name)
        count++
    }

    fun finish(): ByteArray {
        val (start, size) = output.size.toInt() to directory.size.toInt()
        output.writeAll(directory)
        output.writeIntLe(END_HEADER).writeIntLe(0).writeShortLe(count).writeShortLe(count)
        output.writeIntLe(size).writeIntLe(start).writeShortLe(0)
        return output.readByteArray()
    }

    /** What both headers of a file have in common, up to the length of the extra field. */
    private fun Buffer.writeEntry(name: ByteArray, content: ByteArray) {
        writeShortLe(VERSION).writeShortLe(FLAGS).writeShortLe(STORED).writeShortLe(0).writeShortLe(DATE)
        writeIntLe(content.crc32()).writeIntLe(content.size).writeIntLe(content.size)
        writeShortLe(name.size).writeShortLe(0)
    }
}

private fun ByteArray.crc32(): Int =
    fold(-1) { crc, byte -> crc ushr 8 xor crcTable[crc xor byte.toInt() and 0xFF] }.inv()
