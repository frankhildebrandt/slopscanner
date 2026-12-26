package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PagePreparer
import io.hildebrandt.slopscanner.page.PageShape
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Splitting
import io.hildebrandt.slopscanner.page.findFormat
import io.hildebrandt.slopscanner.page.turned
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.PhotoSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import okio.FileSystem
import okio.Path
import okio.SYSTEM

/** Photos of new pages. [isCropped] is true if they already show nothing but the paper. */
data class NewPages(val photos: List<PhotoSource>, val isCropped: Boolean, val splitting: Splitting = Splitting.Automatic) {
    /** A PDF page always ends at the paper's edge, even when shared together with camera photos. */
    internal fun isCropped(source: PhotoSource): Boolean = isCropped || source.page != null
}

/** The pages that were made from [photos], some of which showed an open book. */
class SplitSpreads(val photos: NewPages, val originals: List<Path>)

/** A clean page and its original photo. A page [turnedFrom] another keeps the route drawn on it. */
class NewPage(val photo: Photo, val raw: Photo?, val turnedFrom: Path? = null)

/** Turns photos into clean pages and saves them. */
class PageImporter(private val loader: PhotoLoader, private val preparer: PagePreparer, private val scans: ScanStore) {
    private val splits = mutableMapOf<String, SplitSpreads>()

    /** Creates a scan in the format that suits all of its pages and returns its id. */
    suspend fun create(pages: NewPages, onProgress: (ImportProgress) -> Unit): String = showSteps(onProgress) { show ->
        val import = Import(pages, followsLines = false, show)
        val id = scans.create(import.cleanPages())
        scans.saveStyle(id, PageStyle(import.findFormat(), PageLook.COLOR))
        rememberSplit(id, import, scans.find(id)?.pages.orEmpty().map { it.original })
        id
    }

    /**
     * Adds pages to a scan. They take the place of [replaced] or go to the end. The scan keeps its format
     * unless none of the old pages are left.
     */
    suspend fun add(pages: NewPages, scanId: String, replaced: List<Path>, onProgress: (ImportProgress) -> Unit) = showSteps(onProgress) { show ->
        val import = Import(pages, scans.find(scanId)?.followsLines == true, show)
        val originals = scans.addPages(scanId, import.cleanPages(), replaced)
        val scan = scans.find(scanId) ?: return@showSteps
        if (scan.pages.size == originals.size) scans.saveStyle(scanId, scan.style.copy(format = import.findFormat()))
        rememberSplit(scanId, import, originals)
    }

    /** Returns the new original after a quarter turn to the right, or null if the scan was deleted. */
    suspend fun turn(scanId: String, original: Path): Path? {
        val turned = flow {
            val raw = original.rawPhoto().takeIf(FileSystem.SYSTEM::exists)
            emit(NewPage(loadTurned(original), raw?.let { loadTurned(it) }, turnedFrom = original))
        }
        return scans.addPages(scanId, turned, replaced = listOf(original)).singleOrNull()
    }

    /** What the last import split, but only once. It can be undone by adding the photos again. */
    fun takeSplit(scanId: String): SplitSpreads? = splits.remove(scanId)

    private suspend fun loadTurned(photo: Path): Photo = loader.load(photo).turned(1)

    private fun rememberSplit(scanId: String, import: Import, originals: List<Path>) {
        if (import.hasSplit) splits[scanId] = SplitSpreads(import.pages, originals)
    }

    private inner class Import(
        val pages: NewPages, private val followsLines: Boolean, private val show: suspend (ImportProgress) -> Unit,
    ) {
        private val shapes = mutableListOf<PageShape>()

        val hasSplit: Boolean get() = shapes.size > pages.photos.size

        fun findFormat() = findFormat(shapes)

        fun cleanPages(): Flow<NewPage> = flow {
            pages.photos.forEachIndexed { index, source ->
                val photo = loader.load(source)
                val cleanPages = preparer.prepare(photo, pages.isCropped(source), pages.splitting, followsLines) {
                    show(ImportProgress(index, pages.photos.size, it))
                }
                for (page in cleanPages) {
                    shapes += page.shape
                    emit(NewPage(page.photo, photo.turned(page.quarters)))
                }
            }
        }
    }
}
