package io.hildebrandt.slopscanner.page

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/** Differences that are to be expected between a photographed page and its format. */
private const val RATIO_SPREAD = 0.04
private const val MAX_RATIO_DIFFERENCE = 0.06
private const val LETTER_SPREAD = 0.2

/** The height of capital letters in ordinary text in millimeters, which is 10.5 points in most typefaces. */
private const val USUAL_LETTER_HEIGHT = 2.7

/** Larger letters, as a share of the longer edge, belong to a board, a flip chart or a sign, which has no format from here. */
private const val MAX_LETTER_HEIGHT = 0.025

/**
 * The shape of a page. [ratio] is its longer edge divided by the shorter one. [letterHeight] is the height
 * of the capital letters in most of its text as a share of the longer edge, or null without printed text.
 */
data class PageShape(val ratio: Double, val letterHeight: Double?)

/**
 * Finds the format of a document. A photo does not tell how large a page is and A4 looks just like A5,
 * so the size of the text has to decide. Without text, or if it is as large as on a board, a page is A4 or, like a
 * photo, of no known format. Returns null if no format matches.
 */
fun findFormat(pages: List<PageShape>): PageFormat? {
    if (pages.isEmpty()) return null
    val letterHeight = pages.mapNotNull { it.letterHeight }.medianOrNull()?.takeIf { it < MAX_LETTER_HEIGHT }
    val document = PageShape(pages.map { it.ratio }.median(), letterHeight)
    return PageFormat.entries
        .filter { abs(document.ratio / it.ratio - 1) < MAX_RATIO_DIFFERENCE }
        .filter { document.letterHeight != null || it == PageFormat.A4 }
        .minByOrNull { it.distanceTo(document) }
}

private fun PageFormat.distanceTo(page: PageShape): Double {
    val shape = ((page.ratio / ratio - 1) / RATIO_SPREAD).pow(2)
    val text = page.letterHeight?.let { (ln(it * height / USUAL_LETTER_HEIGHT) / LETTER_SPREAD).pow(2) } ?: 0.0
    return shape + text + rarity
}
