package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.page.CHANNELS
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.page.opaqueColor
import io.hildebrandt.slopscanner.recognition.Box

/** A line of a table or under a heading. It runs from [start] to [end] with its middle at [across], in pixels. */
data class Rule(val isUpright: Boolean, val start: Int, val end: Int, val across: Double, val thickness: Double, val color: Int)

/** Anything darker than this is not paper. The lines of tables are often pale. */
private const val PAPER = 225

/** As shares of the longer edge of the page. */
private const val MIN_LENGTH = 0.035
private const val MAX_THICKNESS = 0.004

/** A line this close to the edge is the edge of the paper. */
private const val EDGE_DISTANCE = 0.02

/** Pixels of a line that are missing in between. */
private const val MAX_GAP = 2

/** How much of a line has paper next to it. In a picture there is none. */
private const val MIN_CLEAR = 0.9

/** How far into a word a line below or above it may reach, and how much of a line may be covered by words. */
private const val WORD_BORDER = 0.2
private const val MAX_COVERED = 0.5

/** The blurred edge of a line. */
private const val BLUR = 2

/** Finds long and thin lines and erases them from the page. In a blurred photo a row of [words] looks like one, too. */
fun Pixels.takeRules(words: List<Box>): List<Rule> {
    val level = takeLevelRules(words, isUpright = false)
    val turned = transposed()
    val upright = turned.takeLevelRules(words.map { Box(it.top, it.left, it.bottom, it.right) }, isUpright = true)
    turned.transposed().colors.copyInto(colors)
    return level + upright
}

private fun Pixels.transposed() = Pixels(height, width, IntArray(colors.size) { colors[it % height * width + it / height] })

private fun Pixels.isInk(x: Int, y: Int): Boolean = y in 0 until height && CHANNELS.minOf { colors[y * width + x].channel(it) } < PAPER

private fun Pixels.takeLevelRules(words: List<Box>, isUpright: Boolean): List<Rule> {
    val edge = maxOf(width, height)
    val lines = mutableListOf<MutableList<Run>>()
    for (y in 0 until height) {
        for (run in findRuns(y, (edge * MIN_LENGTH).toInt())) {
            val line = lines.find { known -> known.any { it.touches(run) } }
            if (line != null) line += run else lines += mutableListOf(run)
        }
    }
    val inside = EDGE_DISTANCE * edge..height - EDGE_DISTANCE * edge
    val maxThickness = (edge * MAX_THICKNESS).coerceAtLeast(3.0)
    return lines.map(::Line).filter { it.across in inside && it.thickness <= maxThickness && isClear(it) && !it.isWithin(words) }.map { line ->
        Rule(isUpright, line.start, line.end, line.across, line.thickness, colorOf(line)).also { erase(line) }
    }
}

/** Neighbouring dark pixels in the row [y]. */
private class Run(val y: Int, val start: Int, val end: Int) {
    val length = end - start + 1

    fun touches(next: Run) = next.y - y in 0..1 && next.start <= end && next.end >= start
}

private class Line(val runs: List<Run>) {
    val start = runs.minOf { it.start }
    val end = runs.maxOf { it.end }
    val rows = runs.minOf { it.y }..runs.maxOf { it.y }
    val thickness = runs.sumOf { it.length }.toDouble() / (end - start + 1)
    val across = runs.sumOf { it.y.toDouble() * it.length } / runs.sumOf { it.length } + 0.5
}

private fun Pixels.findRuns(y: Int, minLength: Int): List<Run> = buildList {
    var start = -1
    var last = -1
    for (x in 0..width) {
        val isInk = x < width && isInk(x, y)
        if (isInk) {
            if (start < 0) start = x
            last = x
        } else if (start >= 0 && (x == width || x - last > MAX_GAP)) {
            if (last - start + 1 >= minLength) add(Run(y, start, last))
            start = -1
        }
    }
}

/** Whether it runs through the middle of words. */
private fun Line.isWithin(words: List<Box>): Boolean = words
    .filter { across > it.top + WORD_BORDER * it.height && across < it.bottom - WORD_BORDER * it.height }
    .sumOf { (minOf(end, it.right) - maxOf(start, it.left)).coerceAtLeast(0) } > MAX_COVERED * (end - start)

/** Whether there is paper above and below the line. */
private fun Pixels.isClear(line: Line): Boolean {
    val distance = line.rows.last - line.rows.first + 1 + BLUR
    val columns = line.start..line.end
    return listOf(line.rows.first - distance, line.rows.last + distance).all { y ->
        columns.count { !isInk(it, y) } >= MIN_CLEAR * (line.end - line.start + 1)
    }
}

private fun Pixels.colorOf(line: Line): Int {
    val inks = line.runs.maxBy { it.length }.let { run -> (run.start..run.end).map { colors[run.y * width + it] } }
    val (red, green, blue) = CHANNELS.map { channel -> inks.map { it.channel(channel) }.sorted()[inks.size / 2] }
    return opaqueColor(red, green, blue)
}

/** Leaves the letters alone that touch the line. */
private fun Pixels.erase(line: Line) {
    val rows = line.rows.first - BLUR..line.rows.last + BLUR
    for (x in (line.start - BLUR).coerceAtLeast(0)..(line.end + BLUR).coerceAtMost(width - 1)) {
        if (isInk(x, rows.first - 1) || isInk(x, rows.last + 1)) continue
        for (y in rows) if (y in 0 until height) colors[y * width + x] = WHITE
    }
}
