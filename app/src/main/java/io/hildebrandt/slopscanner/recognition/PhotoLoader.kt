package io.hildebrandt.slopscanner.recognition

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_EDGE = 3072

/** Every page of a PDF is brought to this size, which is about 230 dpi for A4. */
private const val PDF_EDGE = 2700

/** Loads a photo upright and scaled down to a size that both recognizers can handle. It may also be a page of a PDF. */
class PhotoLoader(private val contentResolver: ContentResolver) {
    /** Throws an [IOException] if the photo is broken, or protected by a password or by another app. */
    suspend fun load(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        try {
            uri.pdfPage?.let { contentResolver.renderPdfPage(uri, it, PDF_EDGE) } ?: decode(uri)
        } catch (e: SecurityException) {
            throw IOException(e)
        }
    }

    private fun decode(uri: Uri): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
            val scale = MAX_EDGE.toFloat() / maxOf(info.size.width, info.size.height)
            if (scale < 1) {
                decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
}
