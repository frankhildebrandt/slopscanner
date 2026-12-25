package io.hildebrandt.slopscanner.recognition

/** From this confidence on a text is print, because the recognizers are unsure about handwriting. */
const val MIN_CONFIDENCE_FOR_PRINT = 0.6f

/** With a larger share of words in doubt, the whole page has to be read in another way. */
private const val MAX_DOUBTFUL_SHARE = 0.3

/**
 * The blocks of text on a photo of a certain [size], and how sure the recognizer is about them from 0 to 1. The
 * [angle] is how far most of the text is turned to the right, in degrees.
 */
data class PageReading(val size: Box, val blocks: List<List<TextLine>>, val confidence: Float, val angle: Float = 0f) {
    val words: List<Word> by lazy { wordsInReadingOrder(blocks) }

    /** The part of the photo that has text. Null if there is none. */
    fun textBox(): Box? = blocks.flatten().flatMap { it.words }.map { it.box }.enclosing()

    val isHandwritten = confidence < MIN_CONFIDENCE_FOR_PRINT

    /** Whether so much is probably wrong that single words are not worth looking at. */
    val isUncertain: Boolean get() = isHandwritten || words.count { !it.isSure } > words.size * MAX_DOUBTFUL_SHARE
}
