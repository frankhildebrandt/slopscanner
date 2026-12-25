package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PhotoQuality
import kotlin.concurrent.Volatile
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.SYSTEM

private const val PHOTO_QUALITY_KEY = "photoQuality"

/** What the user has chosen for the whole app, kept in a [file]. */
class Settings(private val file: Path) {
    /** For the photos of new pages, as they were taken and as they were cut out. */
    @Volatile
    var photoQuality: PhotoQuality = PhotoQuality.entries.find { it.name == read()[PHOTO_QUALITY_KEY] } ?: PhotoQuality.FULL
        set(value) {
            field = value
            write(mapOf(PHOTO_QUALITY_KEY to value.name))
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
