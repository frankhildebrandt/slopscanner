package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.colorsIn
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.width

private const val MIN_CONTRAST = 30

/** How far to look to the left and right of the end of a word. All sizes are shares of the line height. */
private const val REACH_LEFT = 0.7
private const val REACH_RIGHT = 0.8

private const val MAX_GAP = 0.3
private val WIDTHS = 0.13..0.6
private const val MAX_THICKNESS = 0.25
private val POSITIONS = 0.35..0.75

/** A hyphen is wider than it is thick, unlike a full stop. */
private const val MIN_ASPECT = 1.4

/** How dark a pixel has to be to count as ink, from 0 for the paper to 1 for the darkest one. */
private const val INK_LEVEL = 0.35

/** Tells if a hyphen follows the word in [box]. The recognizer often misses those at the end of a line. */
fun Photo.hasHyphenAfter(box: Box): Boolean {
    val top = box.top.coerceAtLeast(0)
    val rows = box.bottom.coerceAtMost(height) - top
    val left = (box.right - rows * REACH_LEFT).toInt().coerceAtLeast(0)
    val columns = (box.right + rows * REACH_RIGHT).toInt().coerceAtMost(width) - left
    if (rows < 2 || columns < 2) return false
    val pixels = colorsIn(Box(left, top, left + columns, top + rows))
    return endsInHyphen(IntArray(pixels.size) { pixels[it].brightness() }, columns)
}

/** Looks at the last mark on a piece of a line, given as rows of [columns] brightness values. */
internal fun endsInHyphen(brightness: IntArray, columns: Int): Boolean {
    val paper = brightness.sortedArray()[brightness.size * 3 / 4]
    val darkest = brightness.min()
    if (paper - darkest < MIN_CONTRAST) return false
    val limit = paper - INK_LEVEL * (paper - darkest)
    val rows = brightness.size / columns
    val inkRows = List(columns) { x -> (0 until rows).filter { brightness[it * columns + x] < limit } }

    val last = inkRows.indexOfLast { it.isNotEmpty() }
    val before = inkRows.take(last).indexOfLast { it.isEmpty() }
    val letter = inkRows.take(before + 1).indexOfLast { it.isNotEmpty() }
    if (last == columns - 1 || letter < 0) return false

    val mark = inkRows.subList(before + 1, last + 1).flatten()
    val width = last - before
    val thickness = mark.max() - mark.min() + 1
    return width.toDouble() / rows in WIDTHS &&
        thickness <= rows * MAX_THICKNESS &&
        width >= thickness * MIN_ASPECT &&
        (mark.max() + mark.min()) / 2.0 / rows in POSITIONS &&
        before - letter <= rows * MAX_GAP
}
