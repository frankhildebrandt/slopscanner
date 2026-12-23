package io.hildebrandt.slopscanner.storage

import android.graphics.Bitmap
import io.hildebrandt.slopscanner.document.joinPages
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.readStyle
import io.hildebrandt.slopscanner.page.renderLook
import io.hildebrandt.slopscanner.page.saveTo
import io.hildebrandt.slopscanner.page.writeStyle
import java.io.File
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val PHOTO_EXTENSION = "jpg"
private const val STYLE_FILE = "style.properties"

/**
 * One photographed page. The [original] never changes and identifies the page, [photo] is what it looks
 * like in the current style. [markdown] is null until the photo has been read for the first time.
 */
data class ScanPage(val original: File, val photo: File, val markdown: String?)

/** A saved document of at least one page. */
data class Scan(val id: String, val style: PageStyle, val pages: List<ScanPage>) {
    val createdAt: Instant = Instant.ofEpochMilli(id.toLong())
    val markdown: String = joinPages(pages.mapNotNull { it.markdown })
}

/**
 * Keeps every scan in a folder of its own, named after the time it was created. A folder holds a
 * numbered photo per page and, once it has been read, a text file of the same name. Edited copies of a
 * photo are named after their look, like 0001.gray.jpg.
 */
class ScanStore(private val directory: File) {
    private val mutex = Mutex()
    private val cache = MutableStateFlow<List<Scan>>(emptyList())
    private val incoming = directory.resolveSibling("incoming")

    /** All scans, the newest first. */
    val scans: Flow<List<Scan>> = cache.onStart { loadAll() }

    suspend fun find(id: String): Scan? = withContext(Dispatchers.IO) { load(File(directory, id)) }

    /** Saves the photos in their order. The scan only appears once all of them have been written. */
    suspend fun create(photos: Flow<Bitmap>): String {
        val id = System.currentTimeMillis().toString()
        change(id) { folder ->
            incoming.deleteRecursively()
            incoming.mkdirs()
            photos.collectIndexed { index, photo -> photo.saveTo(File(incoming, photoName(index))) }
            directory.mkdirs()
            incoming.renameTo(folder)
        }
        return id
    }

    /** Saves the text of the page with this [original], unless the scan has been deleted. */
    suspend fun saveText(id: String, original: File, markdown: String) = change(id) {
        if (original.exists()) textFile(original).writeText(markdown)
    }

    /** Edits the photos if necessary and then changes the style, unless the scan has been deleted. */
    suspend fun saveStyle(id: String, style: PageStyle) = change(id) { folder ->
        for (original in originals(folder)) {
            val photo = editedPhoto(original, style.look)
            if (!photo.exists()) renderLook(original, style.look, photo)
        }
        if (folder.exists()) File(folder, STYLE_FILE).writeStyle(style)
    }

    suspend fun delete(id: String) = change(id) { it.deleteRecursively() }

    /** Changes are made one after another in the order they were asked for. */
    private suspend fun change(id: String, action: suspend (folder: File) -> Unit) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val folder = File(directory, id)
            action(folder)
            val changed = listOfNotNull(load(folder))
            cache.update { scans -> (scans.filter { it.id != id } + changed).newestFirst() }
        }
    }

    private suspend fun loadAll() = withContext(Dispatchers.IO) {
        cache.value = directory.listFiles().orEmpty().mapNotNull(::load).newestFirst()
    }

    private fun load(folder: File): Scan? {
        val originals = originals(folder)
        if (originals.isEmpty()) return null
        val style = File(folder, STYLE_FILE).readStyle()
        val pages = originals.map { original ->
            ScanPage(original, editedPhoto(original, style.look), textFile(original).takeIf(File::exists)?.readText())
        }
        return Scan(folder.name, style, pages)
    }

    private fun originals(folder: File): List<File> =
        folder.listFiles { file -> file.extension == PHOTO_EXTENSION && '.' !in file.nameWithoutExtension }
            .orEmpty().sorted()

    private fun editedPhoto(original: File, look: PageLook): File =
        if (look == PageLook.ORIGINAL) original
        else original.resolveSibling("${original.nameWithoutExtension}.${look.name.lowercase()}.$PHOTO_EXTENSION")

    private fun List<Scan>.newestFirst() = sortedByDescending { it.createdAt }

    private fun photoName(index: Int) = "%04d.%s".format(index + 1, PHOTO_EXTENSION)

    private fun textFile(photo: File) = photo.resolveSibling("${photo.nameWithoutExtension}.md")
}
