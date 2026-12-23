package io.hildebrandt.slopscanner.page

import android.graphics.Bitmap
import io.hildebrandt.slopscanner.recognition.PhotoReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Cuts the photo of an open book into its two pages. */
class SpreadSplitter(private val reader: PhotoReader) {
    /** Returns the left and the right page, or just the [photo] if it shows a single one. */
    suspend fun split(photo: Bitmap): List<Bitmap> = withContext(Dispatchers.Default) {
        if (photo.width <= photo.height) return@withContext listOf(photo)
        val fold = findFold(photo.toPixels(), reader.read(photo).blocks.flatten()) ?: return@withContext listOf(photo)
        listOf(
            Bitmap.createBitmap(photo, 0, 0, fold, photo.height),
            Bitmap.createBitmap(photo, fold, 0, photo.width - fold, photo.height),
        )
    }
}
