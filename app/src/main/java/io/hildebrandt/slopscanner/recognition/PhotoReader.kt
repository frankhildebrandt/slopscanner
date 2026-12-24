package io.hildebrandt.slopscanner.recognition

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.hildebrandt.slopscanner.page.parallelMap
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val MIN_CONFIDENCE_FOR_PRINT = 0.6f

/**
 * The blocks of text on a photo of a certain [size], and how sure the recognizer is about them from 0 to 1. The
 * [angle] is how far most of the text is turned to the right, in degrees.
 */
data class PageReading(val size: Box, val blocks: List<List<TextLine>>, val confidence: Float, val angle: Float = 0f) {
    val words: List<Word> by lazy { wordsInReadingOrder(blocks) }

    /** The part of the photo that has text. Null if there is none. */
    fun textBox(): Box? = blocks.flatten().flatMap { it.words }.map { it.box }.enclosing()

    /** The recognizer only knows print, so it is unsure about handwriting. */
    val isHandwritten = confidence < MIN_CONFIDENCE_FOR_PRINT
}

/** Finds printed words with their position and emphasis, using the ML Kit model bundled in the app. */
class PhotoReader {
    private val client by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    /** Reads the text of a page for good, with its emphasis and all of its hyphens. */
    suspend fun read(photo: Bitmap): PageReading = withContext(Dispatchers.Default) {
        val reading = locate(photo)
        val blocks = reading.blocks.map { lines -> lines.map { it.withHyphen(photo) } }
        val detector = EmphasisDetector(photo.measureInks(blocks.flatten().flatMap { it.words }))
        reading.copy(blocks = blocks.map { lines -> lines.map { TextLine(detector.detect(it.words), it.centerY, it.height) } })
    }

    /** Finds out where the text is. That is all it takes to straighten a page and faster than reading it for good. */
    suspend fun locate(photo: Bitmap): PageReading = withContext(Dispatchers.Default) {
        val text = client.process(InputImage.fromBitmap(photo, 0)).await()
        val blocks = text.textBlocks.map { block -> block.lines.mapNotNull { it.toTextLine() } }
        PageReading(Box(0, 0, photo.width, photo.height), blocks, text.meanConfidence(), text.usualAngle())
    }

    private fun Bitmap.measureInks(words: List<Word>): Map<Word, Ink> =
        words.parallelMap { word -> measureInk(word.box)?.let { word to it } }.filterNotNull().toMap()

    private fun Text.meanConfidence(): Float {
        val confidences = textBlocks.flatMap { it.lines }.flatMap { it.elements }.map { it.confidence }
        return if (confidences.isEmpty()) 0f else confidences.average().toFloat()
    }

    /** Long lines count more than short ones. */
    private fun Text.usualAngle(): Float {
        val angles = textBlocks.flatMap { it.lines }.flatMap { line -> List(line.text.length) { line.angle } }.sorted()
        return angles.getOrElse(angles.size / 2) { 0f }
    }

    private fun Text.Line.toTextLine(): TextLine? {
        val box = boundingBox ?: return null
        val words = elements.mapNotNull { word -> word.boundingBox?.let { Word(word.text, it.toBox()) } }
        return if (words.isEmpty()) null else TextLine(words.joinAmount(), box.centerY(), textHeight() ?: box.height())
    }

    private fun TextLine.withHyphen(photo: Bitmap): TextLine {
        val last = words.last()
        val isMissing = words.size > 1 && last.text.last().isLetter() && photo.hasHyphenAfter(last.box)
        return if (isMissing) TextLine(words.dropLast(1) + last.copy(text = last.text + "-"), centerY, height) else this
    }

    /** The length of the left edge of the text, whose corners start at the top left and go clockwise. */
    private fun Text.Line.textHeight(): Int? = cornerPoints?.let { corners ->
        hypot((corners[3].x - corners[0].x).toFloat(), (corners[3].y - corners[0].y).toFloat()).roundToInt()
    }

    private fun Rect.toBox() = Box(left, top, right, bottom)
}
