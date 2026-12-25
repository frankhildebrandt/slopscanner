package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.openImage
import io.hildebrandt.slopscanner.page.toPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/** Loads photos and pages of PDFs. An address is the path of a file. */
class QuartzPhotoLoader : PhotoLoader {
    override suspend fun load(source: PhotoSource): Photo = withContext(Dispatchers.IO) {
        val page = source.page
        if (page == null) openImage(source.address, PHOTO_EDGE).toPhoto() else renderPdfPage(source.address, page, PDF_EDGE)
    }
}
