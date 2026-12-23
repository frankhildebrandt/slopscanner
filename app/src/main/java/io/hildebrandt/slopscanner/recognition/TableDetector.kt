package io.hildebrandt.slopscanner.recognition

import kotlin.math.abs

private const val MIN_ROWS = 2
private const val MAX_CELL_LENGTH = 30

/** The narrowest gap between two cells, relative to the line height. */
private const val CELL_GAP = 1.2

/** A table and the lines it was built from. The first row is the header. */
class DetectedTable(val rows: List<List<String>>, val lines: Set<TextLine>)

/**
 * Finds neighbouring rows that consist of several short texts with wide gaps between them.
 * Long texts next to each other are columns of a page, not cells.
 */
fun findTables(lines: List<TextLine>): List<DetectedTable> =
    lines.flatMap { it.toCells() }
        .groupIntoRows()
        .splitIntoRuns { it.isTableRow() }
        .filter { it.size >= MIN_ROWS }
        .map { it.toTable() }

private class Cell(val words: List<Word>, val line: TextLine) {
    val left = words.first().box.left
    val text = words.joinToString(" ") { it.text }
    val center = (left + words.last().box.right) / 2
}

private fun TextLine.toCells(): List<Cell> {
    if (hasBullet || listNumber != null) return listOf(Cell(words, this))
    val cells = mutableListOf(mutableListOf(words.first()))
    for ((previous, word) in words.zipWithNext()) {
        if (word.box.left - previous.box.right > height * CELL_GAP) cells += mutableListOf(word) else cells.last() += word
    }
    return cells.map { Cell(it, this) }
}

private fun List<Cell>.groupIntoRows(): List<List<Cell>> {
    val rows = mutableListOf<MutableList<Cell>>()
    for (cell in sortedBy { it.line.centerY }) {
        val row = rows.lastOrNull()
        val isSameRow = row != null && abs(cell.line.centerY - row.first().line.centerY) < cell.line.height / 2
        if (isSameRow) row += cell else rows += mutableListOf(cell)
    }
    return rows.map { row -> row.sortedBy { it.left } }
}

private fun List<Cell>.isTableRow() = size > 1 && all { it.text.length <= MAX_CELL_LENGTH }

/** Returns each stretch of neighbouring elements that match. */
private fun <T> List<T>.splitIntoRuns(matches: (T) -> Boolean): List<List<T>> {
    val runs = mutableListOf(mutableListOf<T>())
    for (element in this) {
        if (matches(element)) runs.last() += element else runs += mutableListOf<T>()
    }
    return runs
}

/** Takes the columns from the fullest row and puts every cell into the column closest to it. */
private fun List<List<Cell>>.toTable(): DetectedTable {
    val columns = maxBy { it.size }.map { it.center }
    val rows = map { row ->
        val cells = row.groupBy { cell -> columns.indices.minBy { abs(columns[it] - cell.center) } }
        columns.indices.map { column -> cells[column].orEmpty().joinToString(" ") { it.text } }
    }
    return DetectedTable(rows, flatten().mapTo(mutableSetOf()) { it.line })
}
