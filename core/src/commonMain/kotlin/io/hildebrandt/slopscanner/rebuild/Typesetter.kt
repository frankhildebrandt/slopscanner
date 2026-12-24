package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.page.GREEN
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.page.median
import io.hildebrandt.slopscanner.page.medianOrNull
import io.hildebrandt.slopscanner.page.parallelMap
import io.hildebrandt.slopscanner.recognition.Emphasis
import kotlin.math.abs

private const val MAX_SAMPLES = 40

/** Lines of another size may have a font of their own if that fits much better than the one of the page. */
private const val MIN_ADVANTAGE = 0.04
private const val MIN_LETTERS_FOR_FONT = 8

/** How far the size of a word can be off, as a share of it. A short word is only measured by its height. */
private const val TOLERANCE = 0.15
private const val TOLERANCE_OF_SHORT_LINES = 0.3
private const val TOLERANCE_OF_SHORT_WORDS = 0.6

/** Font sizes and baselines that differ less than this, as a share of the size, are meant to be the same. */
private const val SAME_SIZE = 0.08
private const val SAME_ROW = 0.2
private const val SAME_ROW_OF_SHORT_WORDS = 0.8

/** Lines that look different from their print have been misread. If they are large, they may be a logo. */
private const val MIN_SIMILARITY = 0.4
private const val MIN_SIMILARITY_OF_LARGE_WORDS = 0.5
private const val LARGE_SIZE = 1.6

/** Chooses font, size and place for the words of a page, so that they look like in the photo. */
class Typesetter(private val fonts: Fonts) {
    /** Leaves out words that look different in every font. */
    fun set(lines: List<List<SeenWord>>): Map<SeenWord, RebuiltText> {
        if (lines.isEmpty()) return emptyMap()
        val family = familyOf(lines.flatten())
        val usualSize = lines.map { line -> line.ofLength().map { it.sizeIn(family) }.median() }.median()
        val setLines = lines.parallelMap { setLine(it, family, usualSize) }
            .filter { it.similarity > if (it.size > LARGE_SIZE * usualSize) MIN_SIMILARITY_OF_LARGE_WORDS else MIN_SIMILARITY }
        val sizes = setLines.map { it.size }.leveled { SAME_SIZE * it }
        val baselines = findBaselines(setLines, usualSize)
        val black = lines.flatten().map { it.ink.color }.filter { it.isGray() }.map { it.channel(GREEN).toDouble() }.medianOrNull() ?: 0.0
        return setLines.flatMapIndexed { index, line -> line.print(sizes[index].toFloat(), baselines[index].toFloat(), black) }.toMap()
    }

    /** The digits in the columns of a table are too short to have a baseline of their own. */
    private fun findBaselines(lines: List<SetLine>, usualSize: Double): List<Double> {
        val (long, short) = lines.partition { it.isLong }
        val known = long.zip(long.map { it.baseline }.leveled { SAME_ROW * usualSize }).toMap()
        val rows = short.associateWith { line ->
            known.values.minByOrNull { abs(it - line.baseline) }?.takeIf { abs(it - line.baseline) < SAME_ROW_OF_SHORT_WORDS * usualSize } ?: line.baseline
        }
        return lines.map { known[it] ?: rows.getValue(it) }
    }

    /** One word of the usual size is enough, because the others may just have been misread. */
    private fun setLine(line: List<SeenWord>, family: FontFamily, usualSize: Double): SetLine {
        val words = line.ofLength()
        val tolerance = if (words.sumOf { it.text.length } < MIN_LETTERS_FOR_FONT) TOLERANCE_OF_SHORT_LINES else TOLERANCE
        val usual = words.filter { abs(it.sizeIn(family) / usualSize - 1) <= if (it.isLong) tolerance else TOLERANCE_OF_SHORT_WORDS }
        if (usual.isNotEmpty()) return SetLine(line, fonts, family, isBold = null, usual.filter { it.isLong }, usualSize)
        val ownFamily = if (words.sumOf { it.text.length } < MIN_LETTERS_FOR_FONT) family else familyOf(line, usual = family)
        val isLarge = words.all { it.sizeIn(family) > usualSize }
        return SetLine(line, fonts, ownFamily, isBold = if (isLarge) isBold(line, ownFamily) else null, words, usualSize)
    }

    /** The [usual] family wins unless another one is clearly better. */
    private fun familyOf(words: List<SeenWord>, usual: FontFamily? = null): FontFamily {
        val samples = words.sampled()
        return FontFamily.entries.maxBy { family ->
            val advantage = if (family == usual) MIN_ADVANTAGE else 0.0
            samples.parallelMap { it.letteringIn(family).similarityTo(it.ink) }.average() + advantage
        }
    }

    private fun isBold(line: List<SeenWord>, family: FontFamily): Boolean {
        fun similarity(isBold: Boolean) = line.sampled().map { it.letteringIn(family, isBold).similarityTo(it.ink) }.average()
        return similarity(isBold = true) > similarity(isBold = false)
    }

    private fun SeenWord.sizeIn(family: FontFamily): Double = letteringIn(family).sizeOf(ink).toDouble()

    private fun SeenWord.letteringIn(family: FontFamily, isBold: Boolean = false) =
        Lettering(text, fonts, Font(family, Emphasis(isBold, word.emphasis.italic)))
}

private fun List<SeenWord>.ofLength(): List<SeenWord> = filter { it.isLong }.ifEmpty { this }

/** Some words from everywhere on the page. */
private fun List<SeenWord>.sampled(): List<SeenWord> =
    ofLength().let { words -> words.filterIndexed { index, _ -> index % ((words.size - 1) / MAX_SAMPLES + 1) == 0 } }

/** Replaces similar values by the one in their middle. */
private fun List<Double>.leveled(tolerance: (Double) -> Double): List<Double> {
    val groups = mutableListOf<MutableList<Double>>()
    for (value in sorted()) {
        val group = groups.lastOrNull()?.takeIf { value - it.first() <= tolerance(it.first()) }
        if (group != null) group += value else groups += mutableListOf(value)
    }
    return map { value -> groups.first { value in it }.median() }
}
