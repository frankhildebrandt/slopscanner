package io.hildebrandt.slopscanner.page

import android.graphics.Bitmap
import io.hildebrandt.slopscanner.recognition.PhotoReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The photo of one page. The [binding] is where it was cut from the other page, or null if it was not. */
class PhotoPart(val photo: Bitmap, val binding: Binding? = null)

/** Cuts the photo of an open book into its two pages. */
class SpreadSplitter(private val reader: PhotoReader) {
    /** Returns the left and the right page, or just the [photo] if it is not to be split. */
    suspend fun split(photo: Bitmap, splitting: Splitting): List<PhotoPart> = withContext(Dispatchers.Default) {
        val fold = when (splitting) {
            Splitting.Automatic -> findFold(photo)
            Splitting.Never -> null
            is Splitting.At -> splitting.fold
        }
        if (fold == null) return@withContext listOf(PhotoPart(photo))
        val (left, right) = photo.cutAt(fold)
        listOf(PhotoPart(left, Binding.RIGHT), PhotoPart(right, Binding.LEFT))
    }

    private suspend fun findFold(photo: Bitmap): Fold? =
        if (photo.width <= photo.height) null else findFold(photo.toPixels(), reader.locate(photo).blocks.flatten())
}
