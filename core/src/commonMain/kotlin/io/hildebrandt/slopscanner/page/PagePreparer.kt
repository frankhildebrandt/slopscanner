package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.PageCorners
import io.hildebrandt.slopscanner.recognition.PageCut
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.PhotoReader
import io.hildebrandt.slopscanner.recognition.findBookPageCut
import io.hildebrandt.slopscanner.recognition.findPageCut
import io.hildebrandt.slopscanner.recognition.recognizable
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PREVIEW_EDGE = 1200.0

/** What is being done to a photo to turn it into a clean page. */
enum class PreparationStep { SEARCHING, CUTTING, SMOOTHING, CLEANING }

/**
 * A photo on its way to a clean page. In the current [step] the part of the [image] within the [outline] is cut out, or
 * what is off by the [shifts] is moved into place, or it gets as clean as the [result].
 */
class Preparation(
    val step: PreparationStep,
    val image: Photo,
    val outline: PageCorners? = null,
    val shifts: ShiftGrid? = null,
    val result: Photo? = null,
)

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
     * The photo of a page that [isCropped] shows nothing but paper. If it [followsLines], everything that looks like a line
     * gets straight. Every step is reported before it is taken, except for the cleaning, whose result is already known by then.
     */
    suspend fun prepare(
        photo: Photo, isCropped: Boolean, splitting: Splitting, followsLines: Boolean, onStep: suspend (Preparation) -> Unit,
    ): List<CleanPage> {
        suspend fun cutOut(cut: PageCut, image: Photo): Photo {
            onStep(Preparation(PreparationStep.CUTTING, image.smallCopy(), outline = cut.corners * image.previewScale))
            return withContext(Dispatchers.Default) { cut.cutOut(image) }
        }

        suspend fun flatten(paper: Photo, reading: PageReading, binding: Binding?): FlatPage =
            flattener.flatten(paper, reading, binding, followsLines) {
                onStep(Preparation(PreparationStep.SMOOTHING, paper.smallCopy(), shifts = it))
            }

        onStep(Preparation(PreparationStep.SEARCHING, photo.smallCopy()))
        val cut = if (isCropped || splitting is Splitting.At) null else findPageCut(photo)
        val whole = if (cut == null) photo else cutOut(cut, photo)
        val paper = withContext(Dispatchers.Default) { whole.recognizable() }
        val isPaper = isCropped || cut != null
        val isBoard = withContext(Dispatchers.Default) { paper.toPixels().isDarkBoard() }
        suspend fun clean(page: FlatPage, quarters: Int): CleanPage {
            val preview = page.photo.smallCopy()
            onStep(Preparation(PreparationStep.CLEANING, preview, result = preview.brightCopy()))
            return CleanPage(page.photo, page.shape, quarters)
        }
        return splitter.split(paper, if (isBoard && splitting == Splitting.Automatic) Splitting.Never else splitting).map { part ->
            if (isBoard) return@map clean(flattener.cleanBoard(part.photo), part.quarters)
            val reading = part.reading ?: reader.locate(part.photo)
            val bookCut = if (part.binding == null && isPaper) null else findBookPageCut(part.photo, reading, part.binding, isPaper)
            val page = if (bookCut == null) flatten(part.photo, reading, part.binding)
            else cutOut(bookCut, part.photo).let { flatten(it, reader.locate(it), part.binding) }
            clean(page, part.quarters)
        }
    }
}

private val Photo.previewScale: Double get() = minOf(1.0, PREVIEW_EDGE / maxOf(width, height))

private suspend fun Photo.smallCopy(): Photo = withContext(Dispatchers.Default) {
    scaled((width * previewScale).roundToInt(), (height * previewScale).roundToInt())
}

/** What the page will look like in the end. */
private suspend fun Photo.brightCopy(): Photo = withContext(Dispatchers.Default) {
    toPixels().also { it.applyLook(PageLook.COLOR) }.toPhoto()
}
