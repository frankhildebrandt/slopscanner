package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.PageCorners
import io.hildebrandt.slopscanner.recognition.PageCut
import io.hildebrandt.slopscanner.recognition.PhotoReader
import io.hildebrandt.slopscanner.recognition.findBookPageCut
import io.hildebrandt.slopscanner.recognition.findPageCut
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PREVIEW_EDGE = 1200.0

/** What is being done to a photo to turn it into a clean page. */
enum class PreparationStep { SEARCHING, CUTTING, FLATTENING, DONE }

/** A photo on its way to a clean page. The [outline] is the part of the [image] that is being cut out. */
class Preparation(val step: PreparationStep, val image: Photo, val outline: PageCorners? = null)

/** Whether a photo of an open book becomes two pages. */
sealed interface Splitting {
    /** If the photo clearly shows one. */
    data object Automatic : Splitting
    data object Never : Splitting

    /** In any case. The fold is a place in the photo as it was taken. */
    data class At(val fold: Fold) : Splitting

    /** The photo is upright and shows one or two pages, as is known from the last time they were made. */
    data class Known(val pageCount: Int) : Splitting
}

/** A page as if it came from a scanner. The photo had to be turned to the right by 90 degrees so many [quarters]. */
class CleanPage(val photo: Photo, val shape: PageShape, val quarters: Int)

/** Turns a photo into clean pages: nothing but the paper, seen from straight above, flat and evenly lit. */
class PagePreparer(private val reader: PhotoReader) {
    private val splitter = SpreadSplitter(reader)
    private val flattener = PageFlattener()

    /**
     * The photo of a page that [isCropped] shows nothing but paper. Every step is reported before it is taken,
     * except for the flattening of a page that has just been cut out, because one can still watch that.
     */
    suspend fun prepare(photo: Photo, isCropped: Boolean, splitting: Splitting, onStep: (Preparation) -> Unit): List<CleanPage> {
        suspend fun show(step: PreparationStep, image: Photo, outline: PageCorners? = null) =
            onStep(Preparation(step, image.smallCopy(), outline?.times(image.previewScale)))

        suspend fun cutOut(cut: PageCut, image: Photo): Photo {
            show(PreparationStep.CUTTING, image, cut.corners)
            return withContext(Dispatchers.Default) { cut.cutOut(image) }
        }

        show(PreparationStep.SEARCHING, photo)
        val cut = if (isCropped || splitting is Splitting.At) null else findPageCut(photo)
        val paper = if (cut == null) photo else cutOut(cut, photo)
        val isPaper = isCropped || cut != null
        return splitter.split(paper, splitting).map { part ->
            val reading = part.reading ?: reader.locate(part.photo)
            val bookCut = if (part.binding == null && isPaper) null else findBookPageCut(part.photo, reading, part.binding, isPaper)
            if (bookCut == null) show(PreparationStep.FLATTENING, part.photo)
            val page = if (bookCut == null) flattener.flatten(part.photo, reading)
            else cutOut(bookCut, part.photo).let { flattener.flatten(it, reader.locate(it)) }
            onStep(Preparation(PreparationStep.DONE, page.photo.brightCopy()))
            CleanPage(page.photo, page.shape, part.quarters)
        }
    }
}

private val Photo.previewScale: Double get() = minOf(1.0, PREVIEW_EDGE / maxOf(width, height))

private suspend fun Photo.smallCopy(): Photo = withContext(Dispatchers.Default) {
    scaled((width * previewScale).roundToInt(), (height * previewScale).roundToInt())
}

/** What the page will look like in the end. */
private suspend fun Photo.brightCopy(): Photo = smallCopy().let { copy ->
    withContext(Dispatchers.Default) {
        copy.toPixels().also { it.applyLook(PageLook.COLOR, PaperLight.measure(it)) }.toPhoto()
    }
}
