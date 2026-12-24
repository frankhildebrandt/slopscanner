package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.page.GREEN
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.page.median
import io.hildebrandt.slopscanner.page.medianOrNull
import io.hildebrandt.slopscanner.recognition.Emphasis

/** Gray print is black in truth if it is not much brighter than the usual ink of the page. */
private const val MAX_BLACK = 140.0
private const val GRAY_DISTANCE = 30

/** Lines that look different from their print have been misread. If they are large, they may be a logo. */
private const val MIN_SIMILARITY = 0.4
private const val MIN_SIMILARITY_OF_LARGE_WORDS = 0.5
private const val LARGE_SIZE = 1.6

private val STRETCHES = 0.5f..1.6f
private val STRETCHES_OF_SHORT_WORDS = 0.8f..1.25f

/**
 * A line of words in one font. If [isBold] is null, that depends on the single words. The [measured] words tell
 * the size of the line. Without any it is the [usualSize].
 */
class SetLine(
    private val words: List<SeenWord>,
    private val fonts: Fonts,
    private val family: FontFamily,
    private val isBold: Boolean?,
    measured: List<SeenWord>,
    usualSize: Double,
) {
    val size: Double = measured.map { it.lettering().sizeOf(it.ink).toDouble() }.medianOrNull() ?: usualSize
    val baseline: Double = words.map { it.baseline() }.median()

    /** Whether the words look like in the photo. */
    private val isRead = words.map { it.lettering().similarityTo(it.ink) }.average() >
        if (size > LARGE_SIZE * usualSize) MIN_SIMILARITY_OF_LARGE_WORDS else MIN_SIMILARITY
    private val printedWords = words.filter { isRead || it.isReplaced }

    val isPrinted: Boolean get() = printedWords.isNotEmpty()
    val isLong: Boolean = words.any { it.isLong }
    private val darkestGray = words.map { it.ink.color }.filter { it.isGray() }.minByOrNull { it.channel(GREEN) }

    /** The [size] and the [baseline] may have been adapted to those of other lines. [usualInk] is how bright black is on this page. */
    fun print(size: Float, baseline: Float, usualInk: Double): List<Pair<SeenWord, RebuiltText>> = printedWords.map { word ->
        val lettering = Lettering(word.print, fonts, word.font())
        val box = word.ink.box
        val stretch = (box.width / (lettering.width * size)).coerceIn(word.stretches())
        val x = (box.left + box.right - lettering.width * size * stretch) / 2 - lettering.left * size * stretch
        word to RebuiltText(word.print, x, baseline, size, stretch, word.font(), colorOf(word, usualInk))
    }

    /** A new word does not have to be as wide as the old one. */
    private fun SeenWord.stretches(): ClosedFloatingPointRange<Float> = when {
        isReplaced -> STRETCHES.start..1f
        isLong -> STRETCHES
        else -> STRETCHES_OF_SHORT_WORDS
    }

    /** Print that has faded gets the color of the rest of the line. */
    private fun colorOf(word: SeenWord, usualInk: Double): Int = when {
        darkestGray == null || !word.ink.color.isGray() -> word.ink.color
        darkestGray.channel(GREEN) < maxOf(MAX_BLACK, usualInk + GRAY_DISTANCE) -> BLACK
        else -> darkestGray
    }

    /** An asterisk does not stand on the line like a letter does. */
    private fun SeenWord.baseline(): Double =
        if (text.any { it.isLetterOrDigit() }) ink.baseline else ink.box.bottom - lettering().bottom * size

    private fun SeenWord.font() = Font(family, Emphasis(isBold ?: word.emphasis.bold, word.emphasis.italic))

    private fun SeenWord.lettering() = Lettering(text, fonts, font())
}
