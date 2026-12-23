package io.hildebrandt.slopscanner.storage

import android.net.Uri
import io.hildebrandt.slopscanner.page.FlatPage
import io.hildebrandt.slopscanner.page.PageFlattener
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageShape
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.findFormat
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.cropToPage
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/** Photos of new pages. [isCropped] is true if they already show nothing but the paper. */
class NewPages(val photos: List<Uri>, val isCropped: Boolean)

/** Turns photos into flat pages and saves them. Tells which page it is working on, counted from 0. */
class PageImporter(
    private val loader: PhotoLoader,
    private val flattener: PageFlattener,
    private val scans: ScanStore,
) {
    /** Creates a scan in the format that suits all of its pages and returns its id. */
    suspend fun create(pages: NewPages, onPage: (Int) -> Unit): String {
        val shapes = mutableListOf<PageShape>()
        val id = scans.create(flatten(pages, onPage).onEach { shapes += it.shape }.map { it.photo })
        scans.saveStyle(id, PageStyle(findFormat(shapes), PageLook.COLOR))
        return id
    }

    /** Adds pages to a scan, which keeps its format. They take the place of [replaced] or go to the end. */
    suspend fun add(pages: NewPages, scanId: String, replaced: File?, onPage: (Int) -> Unit) =
        scans.addPages(scanId, flatten(pages, onPage).map { it.photo }, replaced)

    private fun flatten(pages: NewPages, onPage: (Int) -> Unit): Flow<FlatPage> = flow {
        pages.photos.forEachIndexed { index, uri ->
            onPage(index)
            val photo = loader.load(uri)
            emit(flattener.flatten(if (pages.isCropped) photo else cropToPage(photo)))
        }
    }
}
