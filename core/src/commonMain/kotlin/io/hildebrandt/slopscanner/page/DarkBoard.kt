package io.hildebrandt.slopscanner.page

import kotlin.math.abs

/** The number of cells along the longer edge, and of the pixels that are looked at along the edge of a cell. */
private const val CELLS = 40
private const val SAMPLES = 12

/** On a scale to 255. A camera shows even a black board as gray, but hardly brighter than this. */
private const val MAX_BOARD = 125
private const val MAX_TEXTURE = 22
private const val MIN_CONTRAST = 35

/** How much of a cell has to be the bare board, and in how many cells it has to be. The rest may be posters and magnets. */
private const val MIN_BARE = 0.5
private const val MIN_BOARD_CELLS = 0.7
private const val MAX_BRIGHT_CELLS = 0.15

/** As shares of the pixels and of the cells. Less is dirt or a few lights in the night. */
private const val MIN_WRITING = 0.004
private const val MIN_WRITTEN_CELLS = 0.03

/** Writing is brighter than the board. Print on dark paper or in a shadow is darker. */
private const val MAX_DARK_WRITING = 0.25

/**
 * If the color channels differ more than this, on a scale to 255 and as a share of the brightest one, it is no board but the
 * cover of a book, which should keep its color.
 */
private const val MIN_TINT = 30
private const val MAX_TINT_SHARE = 0.6

/** The brightness of a few pixels and how much of them is writing. */
private class BoardCell(val color: Int, val level: Int, val bareShare: Double, val brightShare: Double, val darkShare: Double) {
    val isBoard: Boolean get() = level <= MAX_BOARD && bareShare >= MIN_BARE
}

/** Whether nearly all of a cropped photo is a dark surface with bright writing, like a blackboard with chalk. */
fun Pixels.isDarkBoard(): Boolean {
    val cells = toBoardCells()
    val board = cells.filter { it.isBoard }
    if (cells.isEmpty() || board.size < MIN_BOARD_CELLS * cells.size || cells.count { it.level > MAX_BOARD } > MAX_BRIGHT_CELLS * cells.size) return false
    val writing = board.sumOf { it.brightShare }
    return writing >= MIN_WRITING * cells.size &&
        board.count { it.brightShare > 0 } >= MIN_WRITTEN_CELLS * cells.size &&
        board.sumOf { it.darkShare } <= MAX_DARK_WRITING * writing &&
        !board.isTinted()
}

/**
 * Makes dark colors bright and bright ones dark, but keeps the hues, so that chalk on a blackboard looks like a pen on paper.
 * Doing it twice changes nothing.
 */
fun Pixels.swapLight() = parallelRows(height) { rows ->
    for (index in rows.first * width until (rows.last + 1) * width) {
        val color = colors[index]
        val change = 255 - CHANNELS.maxOf { color.channel(it) } - CHANNELS.minOf { color.channel(it) }
        colors[index] = opaqueColor(color.channel(RED) + change, color.channel(GREEN) + change, color.channel(BLUE) + change)
    }
}

fun Pixels.withLightSwapped(): Pixels = Pixels(width, height, colors.copyOf()).also { it.swapLight() }

/** Leaves out the outermost cells, which may still show a bit of the frame. */
private fun Pixels.toBoardCells(): List<BoardCell> {
    val size = maxOf(width, height) / CELLS + 1
    val columns = (width - 1) / size + 1
    val rows = (height - 1) / size + 1
    val inner = List(columns * rows) { it }.filter { it % columns in 1..columns - 2 && it / columns in 1..rows - 2 }
    return inner.parallelMap { toBoardCell(it % columns * size, it / columns * size, size) }
}

private fun Pixels.toBoardCell(left: Int, top: Int, size: Int): BoardCell {
    val step = size / SAMPLES + 1
    val sample = (top until minOf(top + size, height) step step).flatMap { y ->
        (left until minOf(left + size, width) step step).map { x -> colors[y * width + x] }
    }.sortedBy { it.brightness() }
    val color = sample[sample.size / 2]
    val level = color.brightness().toInt()
    fun share(isMeant: (difference: Float) -> Boolean) = sample.count { isMeant(it.brightness() - level) } / sample.size.toDouble()
    return BoardCell(color, level, share { abs(it) < MAX_TEXTURE }, share { it > MIN_CONTRAST }, share { it < -MIN_CONTRAST })
}

private fun List<BoardCell>.isTinted(): Boolean {
    val levels = CHANNELS.map { channel -> map { it.color.channel(channel) }.sorted()[size / 2] }
    val tint = levels.max() - levels.min()
    return tint > MIN_TINT && tint > MAX_TINT_SHARE * levels.max()
}
