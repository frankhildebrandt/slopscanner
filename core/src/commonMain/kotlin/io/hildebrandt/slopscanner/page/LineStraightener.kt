package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.TextLine

private const val MIN_POINTS = 4
private const val MAX_POINTS = 60

/**
 * Finds out how a page is warped by following everything on it that should be straight: printed lines, the [lines] of text
 * and the edges of the paper. That works for crumpled paper, too, but also straightens what was never meant to be straight.
 * Returns null if there is not enough to go by.
 */
fun LitPage.findWarp(lines: List<TextLine>): PageBend? {
    val tolerance = tolerance(lines)
    val text = lines.map { it.letterHeight }.medianOrNull()?.let { traceText(it) }.orEmpty()
    val columns = verticalRules()
    val vertical = findMesh(horizontalRules() + text + horizontalEdges(), width, height, tolerance)
    val horizontal = if (columns.isEmpty()) findSidewaysBend(lines) else findMesh(columns, height, width, tolerance)
    return if (vertical == null && horizontal == null) null else PageBend(horizontal, vertical)
}

private fun findMesh(lines: List<List<LinePoint>>, length: Int, depth: Int, tolerance: Double): ShiftMesh? {
    val known = lines.filter { it.size >= MIN_POINTS }.map { it.thinned() }
    return if (known.isEmpty()) null else ShiftMesh.fit(known, length, depth, tolerance)
}

private fun List<LinePoint>.thinned(): List<LinePoint> =
    if (size <= MAX_POINTS) this else List(MAX_POINTS) { this[it * (size - 1) / (MAX_POINTS - 1)] }
