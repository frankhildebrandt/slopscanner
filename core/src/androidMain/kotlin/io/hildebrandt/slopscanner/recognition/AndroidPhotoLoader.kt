package io.hildebrandt.slopscanner.recognition

import android.content.ContentResolver
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.net.toUri
import io.hildebrandt.slopscanner.page.Photo
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads photos and pages of PDFs. An address is a content URI or the path of a file of the app. */
class AndroidPhotoLoader(private val contentResolver: ContentResolver) : PhotoLoader {
    override suspend fun load(source: PhotoSource): Photo = withContext(Dispatchers.IO) {
        val uri = source.address.toUri().let { if (it.scheme == null) Uri.fromFile(File(source.address)) else it }
        try {
            source.page?.let { contentResolver.renderPdfPage(uri, it, PDF_EDGE) } ?: decode(uri)
        } catch (e: SecurityException) {
            throw IOException(e)
        }
    }

    private fun decode(uri: Uri): Photo =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
            val scale = PHOTO_EDGE.toFloat() / maxOf(info.size.width, info.size.height)
            if (scale < 1) {
                decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
}
