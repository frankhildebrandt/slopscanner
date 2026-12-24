package io.hildebrandt.slopscanner.page

import android.graphics.Bitmap
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoReader
import io.hildebrandt.slopscanner.recognition.ReadPhoto
import io.hildebrandt.slopscanner.recognition.locateUpright
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The photo of one page. The [binding] is where it was cut from the other page. In that case it has no
 * [reading] yet. To be upright it has been turned to the right by 90 degrees so many [quarters].
 */
class PhotoPart(val photo: Bitmap, val reading: PageReading?, val binding: Binding? = null, val quarters: Int = 0)

/** Cuts the photo of an open book into its two pages. */
class SpreadSplitter(private val reader: PhotoReader) {
    /** Returns the left and the right page, or just the photo if it is not to be split. */
    suspend fun split(photo: Bitmap, splitting: Splitting): List<PhotoPart> = withContext(Dispatchers.Default) {
        if (splitting is Splitting.At) return@withContext photo.splitAt(splitting.fold)
        val page = reader.locateUpright(photo)
        val fold = if (splitting == Splitting.Automatic) page.findFold() else null
        if (fold == null) listOf(PhotoPart(page.photo, page.reading, quarters = page.quarters))
        else page.photo.splitAt(fold, page.quarters)
    }

    private fun Bitmap.splitAt(fold: Fold, quarters: Int = 0): List<PhotoPart> {
        val (left, right) = cutAt(fold)
        return listOf(PhotoPart(left, null, Binding.RIGHT, quarters), PhotoPart(right, null, Binding.LEFT, quarters))
    }

    private fun ReadPhoto.findFold(): Fold? =
        if (photo.width <= photo.height) null else findFold(photo.toPixels(), reading.blocks.flatten())
}
