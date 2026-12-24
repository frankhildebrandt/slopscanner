package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.useImage
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlinx.cinterop.CValue
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.convert
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGPoint
import platform.Foundation.NSMakeRange
import platform.Vision.VNImageRequestHandler
import platform.Vision.VNRecognizeTextRequest
import platform.Vision.VNRecognizedText
import platform.Vision.VNRecognizedTextObservation
import platform.Vision.VNRectangleObservation
import platform.Vision.VNRequestTextRecognitionLevelAccurate

private val LANGUAGES = listOf("de-DE", "en-US", "es-ES")
private const val CANDIDATES = 5
private val WORD = Regex("""\S+""")

/** Vision knows many alphabets and sometimes takes Latin letters for Cyrillic or Greek ones that look the same. */
private val FOREIGN_LETTER = Regex("""[\u0370-\u1FFF]""")

/** A line of text as Vision has found it. It is turned to the right by [angle] degrees. The [height] is measured along the text. */
internal data class SeenLine(val words: List<Word>, val box: Box, val height: Int, val angle: Float, val confidence: Float) {
    val length: Int get() = words.sumOf { it.text.length }

    fun movedDown(distance: Int) =
        copy(words = words.map { it.copy(box = it.box.movedDown(distance)) }, box = box.movedDown(distance))

    private fun Box.movedDown(distance: Int) = copy(top = top + distance, bottom = bottom + distance)
}

/** Finds the lines of text in an image. */
internal class VisionRecognizer {
    fun recognize(image: Pixels): List<SeenLine> = autoreleasepool {
        val request = VNRecognizeTextRequest().apply {
            recognitionLevel = VNRequestTextRecognitionLevelAccurate
            recognitionLanguages = LANGUAGES
            usesLanguageCorrection = true
        }
        image.useImage { VNImageRequestHandler(it, options = emptyMap<Any?, Any>()).performRequests(listOf(request), null) }
        val corners = Corners(image.width, image.height)
        request.results.orEmpty().filterIsInstance<VNRecognizedTextObservation>().mapNotNull { it.toLine(corners) }
    }

    private fun VNRecognizedTextObservation.toLine(corners: Corners): SeenLine? {
        val text = bestCandidate() ?: return null
        val (topLeft, topRight, _, bottomLeft) = corners.of(this)
        return SeenLine(
            words = text.words(corners).ifEmpty { return null },
            box = corners.boxOf(this),
            height = topLeft.distanceTo(bottomLeft).roundToInt(),
            angle = (atan2(topRight.y - topLeft.y, topRight.x - topLeft.x) * 180 / PI).toFloat(),
            confidence = text.confidence,
        )
    }

    private fun VNRecognizedTextObservation.bestCandidate(): VNRecognizedText? {
        val candidates = topCandidates(CANDIDATES.convert()).filterIsInstance<VNRecognizedText>()
        return candidates.firstOrNull { !FOREIGN_LETTER.containsMatchIn(it.string) } ?: candidates.firstOrNull()
    }

    private fun VNRecognizedText.words(corners: Corners): List<Word> = WORD.findAll(string).mapNotNull { match ->
        val place = boundingBoxForRange(NSMakeRange(match.range.first.convert(), match.value.length.convert()), null)
        place?.let { Word(match.value, corners.boxOf(it)) }
    }.toList()
}

/** Vision tells places as shares of an image, seen from the bottom left. */
internal class Corners(private val width: Int, private val height: Int) {
    /** The corners in pixels, clockwise from the top left of the text. */
    fun of(place: VNRectangleObservation): List<Corner> =
        listOf(place.topLeft, place.topRight, place.bottomRight, place.bottomLeft).map { it.toCorner() }

    fun boxOf(place: VNRectangleObservation): Box = of(place).let { corners ->
        Box(
            corners.minOf { it.x }.roundToInt(), corners.minOf { it.y }.roundToInt(),
            corners.maxOf { it.x }.roundToInt(), corners.maxOf { it.y }.roundToInt(),
        )
    }

    private fun CValue<CGPoint>.toCorner(): Corner = useContents { Corner(x * width, (1 - y) * height) }
}
