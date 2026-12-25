package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box

/** Anything darker than this share of the paper is printed. */
private const val PRINTED = 0.88f

/** The part of a line of pixels that has to be printed at the edge of a photo. The outermost ones of a circle are short. */
private const val MIN_PRINTED = 0.5
private const val MIN_PRINTED_ROUND = 0.3

/** Where photos are printed on a page, given the [cells] that show them. */
class PrintedPhotos(private val grid: CellGrid, cells: BooleanArray, shares: PaperShares) {
    private val roughShapes = grid.findPhotoShapes(cells)
    private val shapes = roughShapes.map { PhotoShape(shares.exactBox(it), it.isRound) }

    /** What does not look like a rectangle or a circle, such as a cut-out figure. */
    private val otherCells = BooleanArray(cells.size) { index ->
        cells[index] && roughShapes.none { index % grid.columns in it.columns && index / grid.columns in it.rows }
    }

    fun contains(x: Int, y: Int): Boolean =
        otherCells[y / grid.size * grid.columns + x / grid.size] || shapes.any { it.contains(x, y) }

    /** Moves each side of a [shape] from outside to the first line of pixels that belongs to the photo. */
    private fun PaperShares.exactBox(shape: PhotoShape): Box {
        val rough = shape.box.let { Box(it.left * grid.size, it.top * grid.size, minOf(it.right * grid.size, width), minOf(it.bottom * grid.size, height)) }
        val columns = rough.left until rough.right
        val rows = rough.top until rough.bottom
        val minPrinted = if (shape.isRound) MIN_PRINTED_ROUND else MIN_PRINTED
        fun isColumn(x: Int) = rows.count { isPrinted(x, it) } >= minPrinted * rows.count()
        fun isRow(y: Int) = columns.count { isPrinted(it, y) } >= minPrinted * columns.count()
        return Box(
            left = around(rough.left, width).firstOrNull(::isColumn) ?: rough.left,
            top = around(rough.top, height).firstOrNull(::isRow) ?: rough.top,
            right = around(rough.right, width).lastOrNull(::isColumn)?.plus(1) ?: rough.right,
            bottom = around(rough.bottom, height).lastOrNull(::isRow)?.plus(1) ?: rough.bottom,
        )
    }

    private fun around(edge: Int, size: Int): IntRange = maxOf(edge - grid.size, 0) until minOf(edge + grid.size, size)

    private fun PaperShares.isPrinted(x: Int, y: Int): Boolean = values[y * width + x] < PRINTED
}
