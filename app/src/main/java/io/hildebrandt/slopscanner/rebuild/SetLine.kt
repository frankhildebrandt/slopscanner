package io.hildebrandt.slopscanner.rebuild

import android.graphics.Color
import io.hildebrandt.slopscanner.page.GREEN
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.page.median
import io.hildebrandt.slopscanner.page.medianOrNull
import io.hildebrandt.slopscanner.recognition.Emphasis

/** Gray print is black in truth if it is not much brighter than the usual ink of the page. */
private const val MAX_BLACK = 140.0
private const val GRAY_DISTANCE = 30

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

    /** How much the words look like in the photo, from 0 to 1. */
    val similarity: Double = words.map { it.lettering().similarityTo(it.ink) }.average()
    val isLong: Boolean = words.any { it.isLong }
    private val darkestGray = words.map { it.ink.color }.filter { it.isGray() }.minByOrNull { it.channel(GREEN) }

    /** The [size] and the [baseline] may have been adapted to those of other lines. [usualInk] is how bright black is on this page. */
    fun print(size: Float, baseline: Float, usualInk: Double): List<Pair<SeenWord, RebuiltText>> = words.map { word ->
        val lettering = word.lettering()
        val box = word.ink.box
        val stretch = (box.width / (lettering.width * size)).coerceIn(if (word.isLong) STRETCHES else STRETCHES_OF_SHORT_WORDS)
        val x = (box.left + box.right - lettering.width * size * stretch) / 2 - lettering.left * size * stretch
        word to RebuiltText(word.text, x, baseline, size, stretch, word.font(), colorOf(word, usualInk))
    }

    /** Print that has faded gets the color of the rest of the line. */
    private fun colorOf(word: SeenWord, usualInk: Double): Int = when {
        darkestGray == null || !word.ink.color.isGray() -> word.ink.color
        darkestGray.channel(GREEN) < maxOf(MAX_BLACK, usualInk + GRAY_DISTANCE) -> Color.BLACK
        else -> darkestGray
    }

    /** An asterisk does not stand on the line like a letter does. */
    private fun SeenWord.baseline(): Double =
        if (text.any { it.isLetterOrDigit() }) ink.baseline else ink.box.bottom - lettering().bottom * size

    private fun SeenWord.font() = Font(family, Emphasis(isBold ?: word.emphasis.bold, word.emphasis.italic))

    private fun SeenWord.lettering() = Lettering(text, fonts, font())
}
