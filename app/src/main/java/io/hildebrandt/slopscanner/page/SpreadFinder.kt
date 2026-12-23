package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import io.hildebrandt.slopscanner.recognition.pageNumber
import io.hildebrandt.slopscanner.recognition.toRows

/** The width of an open book divided by its height. */
private val SPREAD_RATIOS = 1.05..1.9

/** Where the fold can be, as shares of the width. */
private const val MIN_FOLD = 0.38
private const val MAX_FOLD = 0.62

private const val MIN_WORDS_PER_PAGE = 8

/** Words that may reach across the fold because they were misread, as a share of all words. */
private const val MAX_CROSSING = 0.005

/** The fold lies in a shadow that is at least this much darker than the paper on both sides of it. */
private const val MIN_SHADOW = 0.07
private const val SHADOW_REACH = 0.1

/** How far beside the gap the darkest place can be, where a page bends down under its text. */
private const val SHADOW_OFFSET = 0.03
private const val COLUMNS = 240
private const val ROWS = 120

/** Most of a column is paper, so this share of its pixels is not brighter than the paper. */
private const val PAPER_LEVEL = 0.75

/**
 * Finds the fold between two pages of an open book. A sheet with two columns of text also has a gap in its
 * middle, so there must be a shadow too or two page numbers that follow each other. Returns the x
 * coordinate of the fold or null.
 */
fun findFold(photo: Pixels, lines: List<TextLine>): Int? {
    if (photo.width.toDouble() / photo.height !in SPREAD_RATIOS) return null
    val gap = findGap(lines.flatMap { it.words }, photo.width) ?: return null
    val shadow = findShadow(photo, gap)
    return when {
        shadow != null -> shadow
        hasFollowingNumbers(lines, gap) -> (gap.first + gap.last) / 2
        else -> null
    }
}

/** The widest gap near the middle that has text on both sides. */
private fun findGap(words: List<Word>, width: Int): IntRange? {
    val crossing = IntArray(width + 1)
    for (word in words) for (x in word.box.left.coerceIn(0, width)..word.box.right.coerceIn(0, width)) crossing[x]++
    var best: IntRange? = null
    var start: Int? = null
    for (x in (width * MIN_FOLD).toInt()..(width * MAX_FOLD).toInt()) {
        if (crossing[x] > words.size * MAX_CROSSING) {
            start = null
            continue
        }
        val gap = (start ?: x).also { start = it }..x
        if (best == null || gap.last - gap.first > best.last - best.first) best = gap
    }
    return best?.takeIf { gap ->
        val middle = (gap.first + gap.last) / 2
        val left = words.count { it.box.right <= middle }
        minOf(left, words.size - left) >= MIN_WORDS_PER_PAGE
    }
}

/** The place in the gap that is closest to the darkest one, if the paper is brighter on both sides of it. */
private fun findShadow(photo: Pixels, gap: IntRange): Int? {
    val levels = FloatArray(COLUMNS) { photo.paperLevel((it * photo.width + photo.width / 2) / COLUMNS) }
    val offset = (photo.width * SHADOW_OFFSET).toInt()
    val first = (gap.first - offset) * COLUMNS / photo.width
    val last = (gap.last + offset) * COLUMNS / photo.width
    val darkest = (first..last).minBy { levels[it] }
    val reach = (COLUMNS * SHADOW_REACH).toInt()
    val left = levels.slice(darkest - reach until darkest).max()
    val right = levels.slice(darkest + 1..darkest + reach).max()
    val isShadow = levels[darkest] < (1 - MIN_SHADOW) * minOf(left, right)
    return if (isShadow) ((darkest * photo.width + photo.width / 2) / COLUMNS).coerceIn(gap) else null
}

private fun Pixels.paperLevel(x: Int): Float {
    val levels = FloatArray(ROWS) { row ->
        val color = colors[(row * height + height / 2) / ROWS * width + x]
        brightness(color.channel(RED).toFloat(), color.channel(GREEN).toFloat(), color.channel(BLUE).toFloat())
    }
    return levels.apply { sort() }[(ROWS * PAPER_LEVEL).toInt()]
}

/** In a book the left page has an even number and the right one the next. */
private fun hasFollowingNumbers(lines: List<TextLine>, gap: IntRange): Boolean {
    val (left, right) = lines.partition { it.right <= (gap.first + gap.last) / 2 }
    val next = right.outerNumbers()
    return left.outerNumbers().any { it % 2 == 0 && it + 1 in next }
}

private fun List<TextLine>.outerNumbers(): List<Int> =
    toRows().let { it.take(2) + it.takeLast(2) }.flatMap { it.lines }.mapNotNull { it.pageNumber()?.value }
