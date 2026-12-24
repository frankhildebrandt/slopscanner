package io.hildebrandt.slopscanner.recognition

import kotlin.math.abs

private const val MIN_ROWS = 2

/** Rows that are this much further apart than usual belong to different tables. */
private const val MAX_ROW_GAP = 2.2

/** A table and the lines it was built from. The first row is the header. */
class DetectedTable(val rows: List<List<String>>, val lines: Set<TextLine>, val words: List<Word>)

/** Finds table rows that follow each other without any other text in between. Text beside them does not matter. */
fun findTables(lines: List<TextLine>): List<DetectedTable> =
    findRows(lines)
        .splitOffTextBesideRows()
        .withoutTextBesideTables()
        .splitWhere { above, below -> above.isTableRow() != below.isTableRow() }
        .filter { it.first().isTableRow() }
        .flatMap { it.splitAtGaps() }
        .filter { it.size >= MIN_ROWS }
        .map { it.toTable() }

/** The words in the order in which they end up in the text: line by line, and tables row by row. */
fun wordsInReadingOrder(blocks: List<List<TextLine>>): List<Word> {
    val lines = blocks.flatten()
    val tables = findTables(lines)
    val finished = mutableSetOf<DetectedTable>()
    return lines.flatMap { line ->
        val table = tables.find { line in it.lines }
        when {
            table == null -> line.words
            finished.add(table) -> table.words
            else -> emptyList()
        }
    }
}

/**
 * A line of an address can be as high as a row of the table next to it. It goes on in the lines around it, and the
 * other rows of the table have nothing in its place.
 */
private fun List<TableRow>.splitOffTextBesideRows(): List<TableRow> = flatMapIndexed { index, row ->
    val first = row.cells.first()
    val around = listOfNotNull(getOrNull(index - 1), getOrNull(index + 1))
    val tableRows = listOfNotNull(subList(0, index).lastOrNull { it.isTableRow() }, subList(index + 1, size).firstOrNull { it.isTableRow() })
    val isText = row.cells.size > 2 && around.any { it.cells.size == 1 && it.hasColumnOf(first) } && tableRows.none { it.hasColumnOf(first) }
    if (isText) listOf(TableRow(listOf(first)), TableRow(row.cells.drop(1))) else listOf(row)
}

/** Leaves out lines like those of an address that has a list of dates next to it. */
private fun List<TableRow>.withoutTextBesideTables(): List<TableRow> = filterIndexed { index, row ->
    val above = subList(0, index).lastOrNull { it.isTableRow() }
    val below = subList(index + 1, size).firstOrNull { it.isTableRow() }
    row.isTableRow() || above == null || below == null || !row.isBeside(above) || !row.isBeside(below)
}

private fun List<TableRow>.splitAtGaps(): List<List<TableRow>> {
    val distances = zipWithNext { above, below -> below.centerY - above.centerY }.sorted()
    val usual = distances.getOrNull((distances.size - 1) / 2) ?: return listOf(this)
    return splitWhere { above, below -> below.centerY - above.centerY > MAX_ROW_GAP * usual }
}

private fun <T> List<T>.splitWhere(isBreak: (T, T) -> Boolean): List<List<T>> {
    if (isEmpty()) return emptyList()
    val parts = mutableListOf(mutableListOf(first()))
    for ((previous, element) in zipWithNext()) {
        if (isBreak(previous, element)) parts += mutableListOf(element) else parts.last() += element
    }
    return parts
}

/** Takes the columns from the fullest row and puts every cell into the column closest to it. */
private fun List<TableRow>.toTable(): DetectedTable {
    val columns = maxBy { it.cells.size }.cells.map { it.center }
    val rows = map { row ->
        val cells = row.cells.groupBy { cell -> columns.indices.minBy { abs(columns[it] - cell.center) } }
        columns.indices.map { column -> cells[column].orEmpty().joinToString(" ") { it.text } }
    }
    val cells = flatMap { it.cells }
    return DetectedTable(rows, cells.mapTo(mutableSetOf()) { it.line }, cells.flatMap { it.words })
}
