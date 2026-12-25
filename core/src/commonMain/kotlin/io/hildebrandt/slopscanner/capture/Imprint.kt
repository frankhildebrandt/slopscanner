package io.hildebrandt.slopscanner.capture

import kotlin.math.abs

/** Wide enough that it does not matter if the corners of the page are found a bit off. */
private const val CELL = 4

/** How different the cells of two pages are on average, on a scale to 255. */
private const val MIN_DIFFERENCE = 9.0

/** A rough picture of what is on a page, to tell it from other pages. The [levels] are brightnesses, row by row. */
internal class Imprint(levels: List<Int>, columns: Int) {
    private val cells: List<Double> = levels.withIndex()
        .groupBy({ (index, _) -> index / columns / CELL to index % columns / CELL }, { it.value })
        .values.map { it.average() }

    fun showsSamePageAs(other: Imprint): Boolean =
        cells.zip(other.cells).sumOf { (a, b) -> abs(a - b) } < MIN_DIFFERENCE * cells.size
}
