package io.hildebrandt.slopscanner.page

import okio.ByteString.Companion.decodeHex
import okio.FileSystem
import okio.Path
import okio.SYSTEM

/** How good a compressed photo is, as a share of the best that JPEG can do. */
internal const val JPEG_QUALITY = 0.92

private const val COPY_NAME = "slopscanner-page.jpg"
private val pngStart = "89504E47".decodeHex()

/** Whether a photo has been saved without compression. Only its content tells, because its name never changes. */
fun Path.isLossless(): Boolean = FileSystem.SYSTEM.read(this) { rangeEquals(0, pngStart) }

/** The content of a photo as JPEG, for files that would get too large otherwise. */
fun Path.readJpeg(): ByteArray {
    val files = FileSystem.SYSTEM
    if (!isLossless()) return files.read(this) { readByteArray() }
    val copy = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / COPY_NAME
    try {
        openPhoto(this).saveTo(copy)
        return files.read(copy) { readByteArray() }
    } finally {
        files.delete(copy)
    }
}
