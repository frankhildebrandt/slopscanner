package io.hildebrandt.slopscanner.page

private const val GRID_COLUMNS = 12
private const val GRID_ROWS = 24

/** How a page is bent: its margins to the side ([horizontal]) and its lines up and down ([vertical]). */
class PageBend(private val horizontal: Bend?, private val vertical: Bend?) {
    /** How far to the right of its place on a flat page something is, in pixels. */
    fun shiftX(x: Double, y: Double): Double = horizontal?.at(y, x) ?: 0.0

    /** How far below its place on a flat page something is, in pixels. */
    fun shiftY(x: Double, y: Double): Double = vertical?.at(x, y) ?: 0.0

    /** The shifts all over a page of this size. */
    fun toGrid(width: Int, height: Int): ShiftGrid {
        val shifts = (0..GRID_ROWS).flatMap { row ->
            (0..GRID_COLUMNS).flatMap { column ->
                val x = column.toDouble() * width / GRID_COLUMNS
                val y = row.toDouble() * height / GRID_ROWS
                listOf((shiftX(x, y) / width).toFloat(), (shiftY(x, y) / height).toFloat())
            }
        }
        return ShiftGrid(GRID_COLUMNS, GRID_ROWS, shifts)
    }
}

/**
 * A page divided into so many [columns] and [rows]. The [shifts] tell for each corner of its cells, row by row, how far
 * to the right and then how far below its place on a flat page it is, as shares of the width and the height.
 */
class ShiftGrid(val columns: Int, val rows: Int, val shifts: List<Float>)
