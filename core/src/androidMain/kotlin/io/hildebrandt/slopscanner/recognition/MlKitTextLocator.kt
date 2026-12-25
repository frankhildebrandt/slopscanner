package io.hildebrandt.slopscanner.recognition

import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.hildebrandt.slopscanner.page.Photo
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.tasks.await

/** What seems to be text in a drawing is much less certain than the text around it and leans by this many degrees. */
private const val MAX_CONFIDENCE_OF_DRAWING = 0.35f
private const val MIN_LEAN_OF_DRAWING = 5

/** Below this confidence a printed word may well be wrong. From 0.7 on, most of the words found in clean book pages are right. */
private const val MIN_CONFIDENCE_FOR_WORD = 0.65f

/** Uses the ML Kit model bundled in the app. */
class MlKitTextLocator : TextLocator {
    private val client by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override suspend fun locate(photo: Photo): PageReading {
        val text = client.process(InputImage.fromBitmap(photo, 0)).await()
        val confidence = text.meanConfidence()
        val angle = text.usualAngle()
        val isPrint = confidence >= MIN_CONFIDENCE_FOR_PRINT
        val blocks = text.textBlocks
            .map { block -> block.lines.filterNot { isPrint && it.isDrawing(angle) }.mapNotNull { it.toTextLine() } }
            .filter { it.isNotEmpty() }
        return PageReading(Box(0, 0, photo.width, photo.height), blocks, confidence, angle)
    }

    private fun Text.meanConfidence(): Float {
        val confidences = textBlocks.flatMap { it.lines }.flatMap { it.elements }.map { it.confidence }
        return if (confidences.isEmpty()) 0f else confidences.average().toFloat()
    }

    /** Long lines count more than short ones. */
    private fun Text.usualAngle(): Float {
        val angles = textBlocks.flatMap { it.lines }.flatMap { line -> List(line.text.length) { line.angle } }.sorted()
        return angles.getOrElse(angles.size / 2) { 0f }
    }

    private fun Text.Line.isDrawing(usualAngle: Float): Boolean =
        confidence < MAX_CONFIDENCE_OF_DRAWING && abs(angle - usualAngle) > MIN_LEAN_OF_DRAWING

    private fun Text.Line.toTextLine(): TextLine? {
        val box = boundingBox ?: return null
        val words = elements.mapNotNull { word -> word.boundingBox?.let { Word(word.text, it.toBox(), isSure = word.confidence >= MIN_CONFIDENCE_FOR_WORD) } }
        return if (words.isEmpty()) null else TextLine(words.joinAmount(), box.centerY(), textHeight() ?: box.height())
    }

    /** The length of the left edge of the text, whose corners start at the top left and go clockwise. */
    private fun Text.Line.textHeight(): Int? = cornerPoints?.let { corners ->
        hypot((corners[3].x - corners[0].x).toFloat(), (corners[3].y - corners[0].y).toFloat()).roundToInt()
    }

}

internal fun Rect.toBox() = Box(left, top, right, bottom)
