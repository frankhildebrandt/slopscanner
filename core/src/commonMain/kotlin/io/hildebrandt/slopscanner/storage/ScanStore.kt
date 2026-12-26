package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentTag
import io.hildebrandt.slopscanner.event.EventNotes
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.parallelMap
import io.hildebrandt.slopscanner.page.renderLook
import io.hildebrandt.slopscanner.page.saveTo
import io.hildebrandt.slopscanner.route.RouteFile
import io.hildebrandt.slopscanner.route.RouteState
import io.hildebrandt.slopscanner.stay.HotelPlace
import io.hildebrandt.slopscanner.summary.Answer
import io.hildebrandt.slopscanner.summary.Summary
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.SYSTEM

/** Keeps every scan in a folder of its own, named after the time it was created. The [settings] tell how to save photos. */
class ScanStore(private val directory: Path, private val settings: Settings) {
    private val files = FileSystem.SYSTEM
    private val mutex = Mutex()
    private val cache = MutableStateFlow<List<Scan>>(emptyList())
    private val incoming = checkNotNull(directory.parent) / "incoming"

    /** All scans, the newest first. */
    val scans: Flow<List<Scan>> = cache.onStart { loadAll() }

    suspend fun find(id: String): Scan? = withContext(Dispatchers.IO) { folderOf(id).load() }

    /** Saves the pages in their order. The scan only appears once all of them have been written. */
    suspend fun create(pages: Flow<NewPage>): String {
        val id = Clock.System.now().toEpochMilliseconds().toString()
        change(id) {
            receive(pages, firstNumber = 1)
            files.createDirectories(directory)
            files.atomicMove(incoming, directory / id)
        }
        return id
    }

    /**
     * Adds pages, which take the place of [replaced] or else go to the end, and returns their original
     * photos. Nothing changes until all of them have been written, or if the scan has been deleted by then.
     */
    suspend fun addPages(id: String, pages: Flow<NewPage>, replaced: List<Path>): List<Path> = change(id) { folder ->
        receive(pages, folder.nextNumber)
        if (!folder.exists()) return@change emptyList()
        folder.add(ScanFolder(incoming).originals(), replaced)
            .also { folder.renderPhotos(folder.details.style.look) }
    }

    suspend fun saveOrder(id: String, originals: List<Path>) = changeExisting(id) { it.saveOrder(originals) }

    suspend fun deletePage(id: String, original: Path) = changeExisting(id) { it.remove(original) }

    /** Reopening a map right away must wait for the last result to be written. */
    internal suspend fun loadRoute(original: Path): RouteState? = mutex.withLock {
        withContext(Dispatchers.IO) { RouteFile(original).load() }
    }

    /** A route belongs only to its page. Finish saving it before the page can be turned, replaced or deleted. */
    internal suspend fun saveRoute(original: Path, state: RouteState) = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (!files.exists(original)) throw IOException("The map has been deleted")
            RouteFile(original).save(state.taps, state.line, checkNotNull(state.route), state.anchors)
        }
    }

    suspend fun saveText(id: String, original: Path, markdown: String, recognized: String, doubts: Set<Int>) =
        changeExisting(id) { it.saveText(original, markdown, recognized, doubts) }

    /** Saves the number that is printed on a page. */
    suspend fun saveNumber(id: String, original: Path, number: Int) =
        changeExisting(id) { it.saveNumber(original, number) }

    /** Saves the codes that were found on a page. An empty list is remembered as well. */
    suspend fun saveCodes(id: String, original: Path, codes: List<NewCode>) =
        changeExisting(id) { it.saveCodes(original, codes) }

    /** Replaces the last summary. */
    suspend fun saveSummary(id: String, summary: Summary) = changeExisting(id) { it.saveSummary(summary) }

    /** Replaces the answer to the last question. */
    suspend fun saveAnswer(id: String, answer: Answer) = changeExisting(id) { it.saveAnswer(answer) }

    /** Replaces what the language model has last written about the events. */
    suspend fun saveEventNotes(id: String, notes: EventNotes) = changeExisting(id) { it.saveEventNotes(notes) }

    /** Saves where the user wants to be reminded, or null if they do not. */
    suspend fun saveHotelPlace(id: String, place: HotelPlace?) = changeExisting(id) { it.saveHotelPlace(place) }

    /** Null brings back the title from the text. */
    suspend fun saveName(id: String, name: String?) =
        changeExisting(id) { it.details = it.details.copy(name = name) }

    /** From now on the text does not matter for the tags. */
    suspend fun saveTags(id: String, tags: Set<DocumentTag>) =
        changeExisting(id) { it.details = it.details.copy(tags = tags) }

    /** Only matters for pages that are made from now on. */
    suspend fun saveFollowsLines(id: String, followsLines: Boolean) =
        changeExisting(id) { it.details = it.details.copy(followsLines = followsLines) }

    /** Edits the photos if necessary and then changes the style. */
    suspend fun saveStyle(id: String, style: PageStyle) = changeExisting(id) {
        it.renderPhotos(style.look)
        it.details = it.details.copy(style = style)
    }

    /** What all scans take on the disk. */
    suspend fun measure(): StorageUse = withContext(Dispatchers.IO) {
        StorageUse(scanFolders().map { ScanFolder(it).measure() })
    }

    /** Compresses the photos of a scan. That cannot be undone. */
    suspend fun compress(id: String) = changeExisting(id) { it.compress() }

    suspend fun delete(id: String) {
        change(id) { files.deleteRecursively(directory / id) }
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
        files.deleteRecursively(incoming)
        files.createDirectories(incoming)
        pages.collectIndexed { index, page ->
            val original = incoming / photoName(firstNumber + index)
            page.photo.saveTo(original, settings.compressesPhotos)
            page.raw?.saveTo(original.rawPhoto(), settings.compressesPhotos)
            page.turnedFrom?.let { RouteFile(it).turnOnto(original) }
        }
    }

    private fun ScanFolder.renderPhotos(look: PageLook) {
        for (original in originals()) {
            val photo = editedPhoto(original, look)
            if (!files.exists(photo)) renderLook(original, look, photo)
        }
    }

    /** A late library refresh must not replace a more recent change with an older copy of the same scan. */
    private suspend fun loadAll() = mutex.withLock {
        withContext(Dispatchers.IO) {
            cache.value = scanFolders().parallelMap { ScanFolder(it).load() }.filterNotNull().newestFirst()
        }
    }

    private fun scanFolders() = files.listOrNull(directory).orEmpty().filter { it.name.toLongOrNull() != null }

    private fun folderOf(id: String) = ScanFolder(directory / id)

    private fun List<Scan>.newestFirst() = sortedByDescending { it.createdAt }
}
