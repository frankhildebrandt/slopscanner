package io.hildebrandt.slopscanner.page

private const val GRID_COLUMNS = 12
private const val GRID_ROWS = 24

/** How far something is from where it would be on a flat page. */
fun interface Shift {
    /** The distance in pixels at a place [along] the lines and [across] them. */
    fun at(along: Double, across: Double): Double
}

/** Where a point of a line would be on a flat page. */
fun Shift.straighten(point: LinePoint) = LinePoint(point.along, point.across - at(point.along, point.across))

/** How a page is bent: its margins to the side ([horizontal]) and its lines up and down ([vertical]). */
class PageBend(private val horizontal: Shift?, private val vertical: Shift?) {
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
