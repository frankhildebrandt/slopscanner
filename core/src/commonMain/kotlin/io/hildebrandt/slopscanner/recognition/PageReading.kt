package io.hildebrandt.slopscanner.recognition

/** From this confidence on a text is print, because the recognizers are unsure about handwriting. */
const val MIN_CONFIDENCE_FOR_PRINT = 0.6f

/**
 * The blocks of text on a photo of a certain [size], and how sure the recognizer is about them from 0 to 1. The
 * [angle] is how far most of the text is turned to the right, in degrees.
 */
data class PageReading(val size: Box, val blocks: List<List<TextLine>>, val confidence: Float, val angle: Float = 0f) {
    val words: List<Word> by lazy { wordsInReadingOrder(blocks) }

    /** The part of the photo that has text. Null if there is none. */
    fun textBox(): Box? = blocks.flatten().flatMap { it.words }.map { it.box }.enclosing()

    val isHandwritten = confidence < MIN_CONFIDENCE_FOR_PRINT
}
