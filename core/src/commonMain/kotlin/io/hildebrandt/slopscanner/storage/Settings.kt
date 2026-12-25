package io.hildebrandt.slopscanner.storage

import kotlin.concurrent.Volatile
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.SYSTEM

private const val COMPRESS_KEY = "compressPhotos"

/** What the user has chosen for the whole app, kept in a [file]. */
class Settings(private val file: Path) {
    /** Whether the photos of new pages take less space, at the price of small losses. */
    @Volatile
    var compressesPhotos: Boolean = read()[COMPRESS_KEY].toBoolean()
        set(value) {
            field = value
            write(mapOf(COMPRESS_KEY to value.toString()))
        }

    private fun read(): Map<String, String> =
        if (FileSystem.SYSTEM.exists(file)) parseProperties(FileSystem.SYSTEM.read(file) { readUtf8() }) else emptyMap()

    /** If the disk is full, the choice only lasts until the app is ended. */
    private fun write(properties: Map<String, String>) {
        try {
            FileSystem.SYSTEM.createDirectories(checkNotNull(file.parent))
            file.replaceText(properties.toProperties())
        } catch (_: IOException) {
        }
    }
}
