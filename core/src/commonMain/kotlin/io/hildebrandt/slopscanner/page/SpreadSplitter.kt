package io.hildebrandt.slopscanner.page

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
class PhotoPart(val photo: Photo, val reading: PageReading?, val binding: Binding? = null, val quarters: Int = 0)

/** Cuts the photo of an open book into its two pages. */
class SpreadSplitter(private val reader: PhotoReader) {
    /** Returns the left and the right page, or just the photo if it is not to be split. */
    suspend fun split(photo: Photo, splitting: Splitting): List<PhotoPart> = withContext(Dispatchers.Default) {
        when (splitting) {
            Splitting.Automatic -> reader.locateUpright(photo).let { it.splitAt(it.findFold()) }
            Splitting.Never -> reader.locateUpright(photo).splitAt(fold = null)
            is Splitting.At -> photo.splitAt(splitting.fold)
            is Splitting.Known -> photo.splitInto(splitting.pageCount)
        }
    }

    private suspend fun Photo.splitInto(pageCount: Int): List<PhotoPart> {
        val reading = reader.locate(this)
        return if (pageCount == 1) listOf(PhotoPart(this, reading))
        else splitAt(suggestFold(toPixels(), reading.blocks.flatten()))
    }

    private fun ReadPhoto.splitAt(fold: Fold?): List<PhotoPart> =
        if (fold == null) listOf(PhotoPart(photo, reading, quarters = quarters)) else photo.splitAt(fold, quarters)

    private fun Photo.splitAt(fold: Fold, quarters: Int = 0): List<PhotoPart> {
        val (left, right) = cutAt(fold)
        return listOf(PhotoPart(left, null, Binding.RIGHT, quarters), PhotoPart(right, null, Binding.LEFT, quarters))
    }

    private fun ReadPhoto.findFold(): Fold? =
        if (photo.width <= photo.height) null else findFold(photo.toPixels(), reading.blocks.flatten())
}
