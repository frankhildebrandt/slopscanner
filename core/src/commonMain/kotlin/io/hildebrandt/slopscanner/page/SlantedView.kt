package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.TextRow
import io.hildebrandt.slopscanner.recognition.Word
import io.hildebrandt.slopscanner.recognition.pageNumber
import io.hildebrandt.slopscanner.recognition.toRows
import kotlin.math.roundToInt

/** Where the fold can be, as shares of the width. */
private const val MIN_FOLD = 0.38
private const val MAX_FOLD = 0.62

private const val MIN_WORDS_PER_PAGE = 8

/** The space between the texts, as a share of the width. Words on lines below each other have smaller gaps. */
private const val MIN_GAP = 0.01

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

/** A dark place between the texts of two pages. The [clarity] grows with its darkness and the space around it. */
class Shadow(val x: Int, val clarity: Float)

/** A photo and its text as if a fold with this [slant] was upright. */
class SlantedView(private val photo: Pixels, lines: List<TextLine>, private val slant: Float) {
    private val lines = lines.upright(slant, photo.height)
    val gap: IntRange? = findGap(this.lines.flatMap { it.words }, photo.width)
    val middle: Fold? get() = gap?.let { foldAt(it.middle) }

    fun findShadow(): Shadow? = gap?.let { findShadow(photo, it, slant) }

    fun hasFollowingNumbers(): Boolean = gap != null && hasFollowingNumbers(lines, gap)

    /** The fold that is at [x] in the middle of the photo. */
    fun foldAt(x: Int): Fold {
        val shift = slant * photo.height / 2
        return Fold((x - shift) / photo.width, (x + shift) / photo.width)
    }
}

/** Moves the words sideways as if a fold with this [slant] was upright. */
private fun List<TextLine>.upright(slant: Float, height: Int): List<TextLine> = map { line ->
    val shift = (slant * (height / 2 - line.centerY)).roundToInt()
    val words = line.words.map { it.copy(box = it.box.copy(left = it.box.left + shift, right = it.box.right + shift)) }
    TextLine(words, line.centerY, line.height)
}

private val IntRange.middle: Int get() = (first + last) / 2
val IntRange.width: Int get() = last - first

/** The middle half of a gap, which keeps the cut away from the text. */
private val IntRange.inner: IntRange get() = first + width / 4..last - width / 4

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
        if (best == null || gap.width > best.width) best = gap
    }
    return best?.takeIf { gap ->
        val left = words.count { it.box.right <= gap.middle }
        minOf(left, words.size - left) >= MIN_WORDS_PER_PAGE && gap.width >= width * MIN_GAP
    }
}

/** The place in the inner gap that is closest to the darkest one, if the paper is brighter on both sides of it. */
private fun findShadow(photo: Pixels, gap: IntRange, slant: Float): Shadow? {
    val levels = FloatArray(COLUMNS) { photo.paperLevel((it * photo.width + photo.width / 2) / COLUMNS, slant) }
    val offset = (photo.width * SHADOW_OFFSET).toInt()
    val first = (gap.first - offset) * COLUMNS / photo.width
    val last = (gap.last + offset) * COLUMNS / photo.width
    val darkest = (first..last).minBy { levels[it] }
    val reach = (COLUMNS * SHADOW_REACH).toInt()
    val left = levels.slice(darkest - reach until darkest).max()
    val right = levels.slice(darkest + 1..darkest + reach).max()
    val depth = 1 - levels[darkest] / minOf(left, right)
    val x = (darkest * photo.width + photo.width / 2) / COLUMNS
    return if (depth > MIN_SHADOW) Shadow(x.coerceIn(gap.inner), depth * gap.width) else null
}

/** The brightness of the paper along a line with this [slant], which is at [x] in the middle of the photo. */
private fun Pixels.paperLevel(x: Int, slant: Float): Float {
    val levels = FloatArray(ROWS) { row ->
        val y = (row * height + height / 2) / ROWS
        val color = colors[y * width + (x + (slant * (y - height / 2)).roundToInt()).coerceIn(0, width - 1)]
        brightness(color.channel(RED).toFloat(), color.channel(GREEN).toFloat(), color.channel(BLUE).toFloat())
    }
    return levels.apply { sort() }[(ROWS * PAPER_LEVEL).toInt()]
}

/** In a book the left page has an even number and the right one the next. */
private fun hasFollowingNumbers(lines: List<TextLine>, gap: IntRange): Boolean {
    val (left, right) = lines.partition { it.right <= gap.middle }
    val next = right.pageNumbers { it.lines.last().run { with(words.takeLast(1)) } }
    return left.pageNumbers { it.lines.first().run { with(words.take(1)) } }.any { it % 2 == 0 && it + 1 in next }
}

/** The numbers above and below the text. They have a line of their own or are the [outermost] word of a running title. */
private fun List<TextLine>.pageNumbers(outermost: (TextRow) -> TextLine): List<Int> =
    toRows().let { it.take(2) + it.takeLast(2) }.flatMap { it.lines + outermost(it) }.mapNotNull { it.pageNumber()?.value }
