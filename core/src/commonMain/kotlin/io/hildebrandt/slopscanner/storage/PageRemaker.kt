package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PagePreparer
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Preparation
import io.hildebrandt.slopscanner.page.Splitting
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.width
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.SYSTEM

/** Makes pages once more from the photos that were kept, so that older scans get what the app has learned since. */
class PageRemaker(private val loader: PhotoLoader, private val preparer: PagePreparer, private val scans: ScanStore) {
    /**
     * Replaces all pages whose photo is known. They keep their order and have yet to be read. Pages without a
     * photo stay as they are.
     */
    suspend fun remake(scanId: String, onProgress: (ImportProgress) -> Unit) = showSteps(onProgress) { show ->
        val scan = scans.find(scanId) ?: return@showSteps
        val photos = withContext(Dispatchers.IO) { scan.pages.groupByPhoto() }
        photos.forEachIndexed { index, pages ->
            val remade = remake(pages, scan.followsLines) { show(ImportProgress(index, photos.size, it)) }
            if (remade != null) scans.addPages(scanId, remade.asFlow(), replaced = pages.map { it.original })
        }
    }

    /** Returns null if the photo shows more than the page, because the other half of an open book has been deleted. */
    private suspend fun remake(
        pages: List<ScanPage>, followsLines: Boolean, onStep: suspend (Preparation) -> Unit,
    ): List<NewPage>? {
        val raw = loader.load(checkNotNull(pages.first().raw))
        val old = loader.load(pages.first().original)
        val wasCropped = raw.width == old.width && raw.height == old.height
        return preparer.prepare(raw, wasCropped, Splitting.Known(pages.size), followsLines, onStep)
            .takeIf { remade -> remade.first().photo.isWide == old.isWide }
            ?.map { NewPage(it.photo, raw) }
    }
}

/** The two pages of an open book come from the same photo. Pages without a photo are left out. */
internal fun List<ScanPage>.groupByPhoto(): List<List<ScanPage>> {
    val groups = mutableListOf<List<ScanPage>>()
    for (page in filter { it.raw != null }) {
        val left = groups.lastOrNull()?.singleOrNull()
        if (left != null && page.isOtherHalfOf(left)) groups[groups.lastIndex] = listOf(left, page) else groups += listOf(page)
    }
    return groups
}

/** The same photo may also have been added twice, but then the pages are the same, too. */
private fun ScanPage.isOtherHalfOf(left: ScanPage): Boolean =
    checkNotNull(raw).hasSameContentAs(checkNotNull(left.raw)) && !original.hasSameContentAs(left.original)

private fun Path.hasSameContentAs(other: Path): Boolean {
    val files = FileSystem.SYSTEM
    return files.metadata(this).size == files.metadata(other).size &&
        files.read(this) { readByteString() } == files.read(other) { readByteString() }
}

private val Photo.isWide: Boolean get() = width > height
