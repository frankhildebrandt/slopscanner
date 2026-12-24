package io.hildebrandt.slopscanner.recognition

import kotlin.math.abs

private const val MAX_CELL_LENGTH = 30

/** One cell out of this many may be longer, because it describes what the others are about. */
private const val CELLS_PER_DESCRIPTION = 3

/** The narrowest gap between two cells, relative to the line height and to the width of a letter. */
private const val CELL_GAP_HEIGHTS = 1.2
private const val CELL_GAP_LETTERS = 2.2

/** Neighbouring cells of a row differ in height by less than this share of the line height. */
private const val ROW_TOLERANCE = 0.5

/** A piece of a [line] with wide gaps around it. */
class TableCell(val words: List<Word>, val line: TextLine) {
    val left: Int = words.first().box.left
    val right: Int = words.last().box.right
    val center: Int = (left + right) / 2
    val text: String = words.joinToString(" ") { it.text }

    fun sharesColumnWith(other: TableCell): Boolean = left <= other.right && right >= other.left
}

/** Cells that stand next to each other, from left to right. */
class TableRow(val cells: List<TableCell>) {
    val column: Int = cells.first().line.column
    val centerY: Double = cells.map { it.line.centerY }.average()

    fun isBeside(other: TableRow): Boolean =
        cells.last().right < other.cells.first().left || cells.first().left > other.cells.last().right

    fun hasColumnOf(cell: TableCell): Boolean = cells.any { it.sharesColumnWith(cell) }

    fun distanceTo(other: TableRow): Double = abs(centerY - other.centerY)
}

/**
 * Finds rows of several short texts with wide gaps between them. Long texts next to each other are columns
 * of a page, not cells. Every cell is compared with the one before it, so rows may be tilted or curved.
 */
fun findTableRows(lines: List<TextLine>): List<TableRow> = findRows(lines).filter { it.isTableRow() }

/** All rows of one column of the page after the other from top to bottom, including lines of text that have nothing next to them. */
fun findRows(lines: List<TextLine>): List<TableRow> {
    val rows = mutableListOf<MutableList<TableCell>>()
    for (cell in lines.flatMap { it.toCells() }.sortedBy { it.left }) {
        val row = rows.filter { it.last().line.column == cell.line.column && it.last().right <= cell.left }
            .minByOrNull { it.last().distanceTo(cell) }
            ?.takeIf { it.last().distanceTo(cell) < ROW_TOLERANCE * cell.line.height }
        if (row != null) row += cell else rows += mutableListOf(cell)
    }
    return rows.map { TableRow(it) }.sortedWith(compareBy({ it.column }, { it.centerY }))
}

fun TableRow.isTableRow(): Boolean =
    cells.size > 1 && cells.count { it.text.length > MAX_CELL_LENGTH } * CELLS_PER_DESCRIPTION <= cells.size

private fun TableCell.distanceTo(other: TableCell): Int = abs(line.centerY - other.line.centerY)

private fun TextLine.toCells(): List<TableCell> {
    if (hasBullet || listNumber != null) return listOf(TableCell(words, this))
    val letterWidth = words.sumOf { it.box.width }.toDouble() / words.sumOf { it.text.length }
    val gap = maxOf(height * CELL_GAP_HEIGHTS, letterWidth * CELL_GAP_LETTERS)
    val cells = mutableListOf(mutableListOf(words.first()))
    for ((previous, word) in words.zipWithNext()) {
        if (word.box.left - previous.box.right > gap) cells += mutableListOf(word) else cells.last() += word
    }
    return cells.map { TableCell(it, this) }
}
