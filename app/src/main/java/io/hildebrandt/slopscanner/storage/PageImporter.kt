package io.hildebrandt.slopscanner.storage

import android.graphics.Bitmap
import android.net.Uri
import io.hildebrandt.slopscanner.page.PageFlattener
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageShape
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.SpreadSplitter
import io.hildebrandt.slopscanner.page.cutAt
import io.hildebrandt.slopscanner.page.findFormat
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.cropToPage
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Whether a photo of an open book becomes two pages. */
sealed interface Splitting {
    /** If the photo clearly shows one. */
    data object Automatic : Splitting
    data object Never : Splitting

    /** In any case. The [fold] is a share of the width of the photo. */
    data class At(val fold: Float) : Splitting
}

/** Photos of new pages. [isCropped] is true if they already show nothing but the paper. */
data class NewPages(val photos: List<Uri>, val isCropped: Boolean, val splitting: Splitting = Splitting.Automatic)

/** The pages that were made from [photos], some of which seemed to show an open book. */
class SplitSpreads(val photos: NewPages, val originals: List<File>)

/** Turns photos into flat pages and saves them. Tells which photo it is working on, counted from 0. */
class PageImporter(
    private val loader: PhotoLoader,
    private val splitter: SpreadSplitter,
    private val flattener: PageFlattener,
    private val scans: ScanStore,
) {
    private val splits = mutableMapOf<String, SplitSpreads>()

    /** Creates a scan in the format that suits all of its pages and returns its id. */
    suspend fun create(pages: NewPages, onPhoto: (Int) -> Unit): String {
        val import = Import(pages, onPhoto)
        val id = scans.create(import.flatPhotos())
        scans.saveStyle(id, PageStyle(import.findFormat(), PageLook.COLOR))
        rememberSplit(id, import, scans.find(id)?.pages.orEmpty().map { it.original })
        return id
    }

    /**
     * Adds pages to a scan. They take the place of [replaced] or go to the end. The scan keeps its format
     * unless none of the old pages are left.
     */
    suspend fun add(pages: NewPages, scanId: String, replaced: List<File>, onPhoto: (Int) -> Unit) {
        val import = Import(pages, onPhoto)
        val originals = scans.addPages(scanId, import.flatPhotos(), replaced)
        val scan = scans.find(scanId) ?: return
        if (scan.pages.size == originals.size) scans.saveStyle(scanId, scan.style.copy(format = import.findFormat()))
        rememberSplit(scanId, import, originals)
    }

    /** What the last import split, but only once. It can be undone by adding the photos again. */
    fun takeSplit(scanId: String): SplitSpreads? = splits.remove(scanId)

    private fun rememberSplit(scanId: String, import: Import, originals: List<File>) {
        if (import.hasSplit) splits[scanId] = SplitSpreads(import.pages, originals)
    }

    private inner class Import(val pages: NewPages, private val onPhoto: (Int) -> Unit) {
        private val shapes = mutableListOf<PageShape>()

        /** Only what the app has decided on its own. */
        val hasSplit: Boolean get() = pages.splitting == Splitting.Automatic && shapes.size > pages.photos.size

        fun findFormat() = findFormat(shapes)

        fun flatPhotos(): Flow<Bitmap> = flow {
            pages.photos.forEachIndexed { index, uri ->
                onPhoto(index)
                for (photo in split(crop(loader.load(uri)))) {
                    val page = flattener.flatten(photo)
                    shapes += page.shape
                    emit(page.photo)
                }
            }
        }

        private suspend fun crop(photo: Bitmap) = if (pages.isCropped) photo else cropToPage(photo)

        private suspend fun split(photo: Bitmap): List<Bitmap> = when (val splitting = pages.splitting) {
            Splitting.Automatic -> splitter.split(photo)
            Splitting.Never -> listOf(photo)
            is Splitting.At -> photo.cutAt((photo.width * splitting.fold).roundToInt())
        }
    }
}
