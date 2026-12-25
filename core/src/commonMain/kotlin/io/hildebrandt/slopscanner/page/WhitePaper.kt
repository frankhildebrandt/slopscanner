package io.hildebrandt.slopscanner.page

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/** Print leaves most of the paper blank. White letters on a pale box are bright as well, but most of their cell is not. */
private const val EVEN = 0.88f
private const val MIN_EVEN_CELLS = 20
private const val BRIGHT_PERCENTILE = 0.6

private const val FIT_ROUNDS = 12
private const val USUAL_TINT_DIFFERENCE = 0.02
private const val USUAL_DARKENING = 0.05

/** Printed color changes the tint more than this. Light from two sides does not. */
private const val MAX_TINT_DIFFERENCE = 0.04
private const val BLANK = 0.95f

/** How much darker than its neighbour a cell may be. Shadows are soft, the edge of a gray box is not. */
private const val MAX_DARKENING = 0.93f

/** Smaller areas are light spots in a picture. */
private const val MIN_AREA = 0.05

/** A page has a lot of paper or at least a white border. A photo that fills the page has neither. */
private const val MIN_PAPER = 0.4
private const val MIN_PAPER_IN_MARGIN = 0.6

/** How far each cell is from the light on the paper, as logarithms. */
private class LightDifference(val tint: DoubleArray, val brightness: DoubleArray)

/**
 * Finds the cells that show white paper on a cropped page, also in shadows. Pictures, maps and pale colored boxes do not
 * count. A dark area without color is a shadow if it comes in from the edge of the page, and otherwise a gray box. Returns
 * null for a photo that fills the page.
 */
fun CellGrid.findWhitePaper(): BooleanArray? {
    val difference = compareWithLight() ?: return null
    fun isPaper(index: Int) = difference.tint[index] < MAX_TINT_DIFFERENCE && this[index].evenness > EVEN
    val margin = margin().toSet()
    val blank = indices.filter {
        isPaper(it) && this[it].evenness > BLANK && (it in margin || difference.brightness[it] > -USUAL_DARKENING)
    }
    val paper = follow(blank) { from, to -> isPaper(to) && this[to].brightness > MAX_DARKENING * this[from].brightness }
    return largeAreasOf(paper).takeIf(::isPage)
}

/**
 * Light changes smoothly across a page and print makes paper darker or colored. So the light is fitted again and again,
 * and each time a cell counts less the more it looks printed. It starts with the brightest cells. Returns null if there is
 * hardly any even area.
 */
private fun CellGrid.compareWithLight(): LightDifference? {
    val even = indices.filter { this[it].evenness > EVEN }.sortedBy { this[it].brightness }
    if (even.size < MIN_EVEN_CELLS) return null
    val tints = SmoothSurface(this, degree = 1)
    val lights = SmoothSurface(this, degree = 2)
    val reds = logarithms { it.levels[0] / it.levels[2] }
    val greens = logarithms { it.levels[1] / it.levels[2] }
    val brightness = logarithms { it.brightness }
    val weights = DoubleArray(indices.count())
    even.drop((even.size * BRIGHT_PERCENTILE).toInt()).forEach { weights[it] = 1.0 }

    fun compare(): LightDifference {
        val red = tints.deviations(reds, weights)
        val green = tints.deviations(greens, weights)
        return LightDifference(DoubleArray(red.size) { maxOf(abs(red[it]), abs(green[it])) }, lights.deviations(brightness, weights))
    }
    repeat(FIT_ROUNDS - 1) {
        val difference = compare()
        even.forEach { weights[it] = difference.weight(it) }
    }
    return compare()
}

private fun CellGrid.logarithms(value: (Cell) -> Float) = DoubleArray(indices.count()) { ln(value(this[it]).toDouble()) }

private fun LightDifference.weight(index: Int): Double =
    1 / (1 + (tint[index] / USUAL_TINT_DIFFERENCE).pow(2) + (minOf(brightness[index], 0.0) / USUAL_DARKENING).pow(2))

private fun CellGrid.largeAreasOf(paper: BooleanArray): BooleanArray {
    val large = BooleanArray(paper.size)
    areasOf(paper).filter { it.size >= MIN_AREA * paper.size }.flatten().forEach { large[it] = true }
    return large
}

private fun CellGrid.isPage(paper: BooleanArray): Boolean {
    val margin = margin()
    return paper.count { it } >= MIN_PAPER * paper.size || margin.count { paper[it] } >= MIN_PAPER_IN_MARGIN * margin.size
}
