package io.hildebrandt.slopscanner.recognition

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val MIN_CONFIDENCE_FOR_PRINT = 0.6f

/** The blocks of text on a photo of a certain [size], and how sure the recognizer is about them from 0 to 1. */
class PageReading(val size: Box, val blocks: List<List<TextLine>>, confidence: Float) {
    val words: List<Word> by lazy { wordsInReadingOrder(blocks) }

    /** The part of the photo that has text. Null if there is none. */
    fun textBox(): Box? = blocks.flatten().flatMap { it.words }.map { it.box }.enclosing()

    /** The recognizer only knows print, so it is unsure about handwriting. */
    val isHandwritten = confidence < MIN_CONFIDENCE_FOR_PRINT
}

/** Finds printed words with their position and emphasis, using the ML Kit model bundled in the app. */
class PhotoReader {
    private val client by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    suspend fun read(photo: Bitmap): PageReading = withContext(Dispatchers.Default) {
        val text = client.process(InputImage.fromBitmap(photo, 0)).await()
        val blocks = text.textBlocks.map { block -> block.lines.mapNotNull { it.toTextLine()?.withHyphen(photo) } }
        val words = blocks.flatten().flatMap { it.words }
        val inks = words.mapNotNull { word -> photo.measureInk(word.box)?.let { word to it } }.toMap()
        val detector = EmphasisDetector(inks)
        val withEmphasis = blocks.map { lines ->
            lines.map { TextLine(detector.detect(it.words), it.centerY, it.height) }
        }
        PageReading(Box(0, 0, photo.width, photo.height), withEmphasis, text.meanConfidence())
    }

    private fun Text.meanConfidence(): Float {
        val confidences = textBlocks.flatMap { it.lines }.flatMap { it.elements }.map { it.confidence }
        return if (confidences.isEmpty()) 0f else confidences.average().toFloat()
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
