package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.parallelMap
import io.hildebrandt.slopscanner.page.renderLook
import io.hildebrandt.slopscanner.page.saveTo
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Keeps every scan in a folder of its own, named after the time it was created. */
class ScanStore(private val directory: File) {
    private val mutex = Mutex()
    private val cache = MutableStateFlow<List<Scan>>(emptyList())
    private val incoming = directory.resolveSibling("incoming")

    /** All scans, the newest first. */
    val scans: Flow<List<Scan>> = cache.onStart { loadAll() }

    suspend fun find(id: String): Scan? = withContext(Dispatchers.IO) { folderOf(id).load() }

    /** Saves the pages in their order. The scan only appears once all of them have been written. */
    suspend fun create(pages: Flow<NewPage>): String {
        val id = System.currentTimeMillis().toString()
        change(id) {
            receive(pages, firstNumber = 1)
            directory.mkdirs()
            incoming.renameTo(File(directory, id))
        }
        return id
    }

    /**
     * Adds pages, which take the place of [replaced] or else go to the end, and returns their original
     * photos. Nothing changes until all of them have been written, or if the scan has been deleted by then.
     */
    suspend fun addPages(id: String, pages: Flow<NewPage>, replaced: List<File>): List<File> = change(id) { folder ->
        receive(pages, folder.nextNumber)
        if (!folder.exists()) return@change emptyList()
        folder.add(ScanFolder(incoming).originals(), replaced)
            .also { folder.renderPhotos(folder.details.style.look) }
    }

    suspend fun saveOrder(id: String, originals: List<File>) = changeExisting(id) { it.saveOrder(originals) }

    suspend fun deletePage(id: String, original: File) = changeExisting(id) { it.remove(original) }

    suspend fun saveText(id: String, original: File, markdown: String) =
        changeExisting(id) { it.saveText(original, markdown) }

    /** Saves the number that is printed on a page. */
    suspend fun saveNumber(id: String, original: File, number: Int) =
        changeExisting(id) { it.saveNumber(original, number) }

    /** Null brings back the title from the text. */
    suspend fun saveName(id: String, name: String?) =
        changeExisting(id) { it.details = it.details.copy(name = name) }

    /** From now on the text does not matter for the kind. */
    suspend fun saveKind(id: String, kind: DocumentKind) =
        changeExisting(id) { it.details = it.details.copy(kind = kind) }

    /** Edits the photos if necessary and then changes the style. */
    suspend fun saveStyle(id: String, style: PageStyle) = changeExisting(id) {
        it.renderPhotos(style.look)
        it.details = it.details.copy(style = style)
    }

    suspend fun delete(id: String) {
        change(id) { File(directory, id).deleteRecursively() }
    }

    /** Does nothing if the scan has been deleted. */
    private suspend fun changeExisting(id: String, action: (ScanFolder) -> Unit) =
        change(id) { if (it.exists()) action(it) }

    /** Changes are made one after another in the order they were asked for. */
    private suspend fun <T> change(id: String, action: suspend (ScanFolder) -> T): T = mutex.withLock {
        withContext(Dispatchers.IO) {
            val folder = folderOf(id)
            action(folder).also {
                val changed = listOfNotNull(folder.load())
                cache.update { scans -> (scans.filter { it.id != id } + changed).newestFirst() }
            }
        }
    }

    /** Writes new photos to a place where nobody sees them yet. */
    private suspend fun receive(pages: Flow<NewPage>, firstNumber: Int) {
        incoming.deleteRecursively()
        incoming.mkdirs()
        pages.collectIndexed { index, page ->
            val original = File(incoming, photoName(firstNumber + index))
            page.photo.saveTo(original)
            page.raw?.saveTo(original.rawPhoto())
        }
    }

    private fun ScanFolder.renderPhotos(look: PageLook) {
        for (original in originals()) {
            val photo = editedPhoto(original, look)
            if (!photo.exists()) renderLook(original, look, photo)
        }
    }

    private suspend fun loadAll() = withContext(Dispatchers.IO) {
        cache.value = directory.listFiles().orEmpty().asList().parallelMap { ScanFolder(it).load() }.filterNotNull().newestFirst()
    }

    private fun folderOf(id: String) = ScanFolder(File(directory, id))

    private fun List<Scan>.newestFirst() = sortedByDescending { it.createdAt }
}
