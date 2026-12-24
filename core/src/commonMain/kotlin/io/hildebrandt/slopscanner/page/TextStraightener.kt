package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import io.hildebrandt.slopscanner.recognition.findTableRows

private const val MIN_WORDS = 3
private const val MIN_POINTS = 9

/** Lines of text follow the curve of an open book, while its columns are at most tilted. */
private val LINES = BendShape(degree = 4, changes = 2)
private val COLUMNS = BendShape(degree = 1, changes = 1)

/** As a share of the height of a line, or of the page if it has no text. */
private const val TEXT_TOLERANCE = 0.25
private const val PAGE_TOLERANCE = 0.003

private const val MIN_SHIFT = 1.0

/**
 * Straightens a [page] by its text and the edges of the paper. The sides of the text count more than those of the
 * paper, which may be curled, unless both zigzag at the folds of a letter. Returns the same page if there is nothing
 * to do. What gets moved in from outside of the page has to be narrow enough to be painted over later.
 */
fun Pixels.straighten(lines: List<TextLine>, page: LitPage): Pixels {
    val tolerance = tolerance(lines)
    val rows = findStraightRows(lines).map { page.baselineOf(it) } + page.horizontalEdges()
    val columns = findColumns(lines, 2 * tolerance).let { if (it.sumOf(List<LinePoint>::size) < MIN_POINTS) it + page.verticalEdges() else it }
    val vertical = findBend(rows, width, LINES, tolerance)?.takeIf { it.size in MIN_SHIFT..MAX_TABLE_DEPTH * height }
    val creased = findCreasedBend(findMargins(lines, tolerance) + page.verticalEdges(), height, COLUMNS, tolerance)
    val horizontal = (creased ?: findBend(columns, height, COLUMNS, tolerance))?.takeIf { it.size in MIN_SHIFT..MAX_TABLE_DEPTH * width }
    return if (vertical == null && horizontal == null) this else shift(horizontal, vertical)
}

/** Lines of text and rows of tables, whose cells are often too short to have a direction of their own. */
private fun findStraightRows(lines: List<TextLine>): List<List<Word>> =
    lines.map { it.words }.filter { it.size >= MIN_WORDS } + findTableRows(lines).map { row -> row.cells.flatMap { it.words } }

private fun LitPage.baselineOf(words: List<Word>): List<LinePoint> =
    words.map { LinePoint((it.box.left + it.box.right) / 2.0, findBaseline(it.box)) }

private fun Pixels.tolerance(lines: List<TextLine>): Double =
    if (lines.isEmpty()) PAGE_TOLERANCE * maxOf(width, height)
    else TEXT_TOLERANCE * lines.map { it.height.toDouble() }.median()

private fun findBend(lines: List<List<LinePoint>>, length: Int, shape: BendShape, tolerance: Double): Bend? {
    val known = lines.filter { it.isNotEmpty() }
    return if (known.sumOf { it.size } < MIN_POINTS) null else Bend.fit(known, length, shape, tolerance)
}
