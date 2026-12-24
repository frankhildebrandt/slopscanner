package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.page.CHANNELS
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.enclosing

val WHITE = 0xFFFFFFFF.toInt()
val BLACK = 0xFF000000.toInt()

/** Anything darker than this, at least in one color, is not paper. */
private const val PAPER = 232

/** The number of cells along the longer edge of the page. What is in neighbouring cells belongs together. */
private const val CELLS = 160
private const val REACH = 2
private const val MIN_CELL_INK = 3

/** As shares of the longer edge of the page. Anything smaller is dirt, unless it is as dark as a bullet. */
private const val MIN_SIZE = 0.012
private const val MIN_BULLET = 0.003
private const val BULLET_INK = 110

/** Something at the edge that is long and thin or has little ink is what is left of the table or another page. */
private const val EDGE_DISTANCE = 0.05
private const val EDGE_DEPTH = 0.1
private const val MIN_REMNANT_LENGTH = 3
private const val MAX_REMNANT_INK = 0.2

/** The darkest parts of a picture are darker than this. Stains and print that shines through are pale. */
private const val MAX_PICTURE_INK = 170
private const val INK_PERCENTILE = 0.1

/** Crumpled paper is full of pale lines. They are left out by looking only at what is as dark as this. */
private const val DARK = 110
private const val MIN_TEXTURE_SIZE = 0.5
private const val MAX_TEXTURE_INK = 0.35
private const val MIN_PICTURE_INK = 0.25

/** Finds everything that is left on a page after its words and lines have been erased, except for a few [unread] ones. */
fun Pixels.findPictures(unread: List<Box>): List<Box> {
    val areas = findAreas(PAPER)
    return (if (areas.any(::isTexture)) findAreas(DARK) else areas)
        .filter { area -> isPicture(area) && (!isRemnant(area) || unread.any { it.overlaps(area) }) }
}

private fun Box.overlaps(other: Box) = left < other.right && other.left < right && top < other.bottom && other.top < bottom

private fun Pixels.findAreas(level: Int): List<Box> {
    val grid = InkGrid(this, size = maxOf(width, height) / CELLS + 1, level)
    return grid.findAreas().mapNotNull { cells -> tightBox(cells.map(grid::boxOf), level) }
}

/** Whether something is a drawing or a photo. What is printed inside of it is a part of it. */
fun Pixels.isDense(box: Box): Boolean = countInk(box, PAPER) > MIN_PICTURE_INK * box.width * box.height

private fun Pixels.isTexture(box: Box): Boolean {
    val size = box.width.toDouble() * box.height
    return size > MIN_TEXTURE_SIZE * width * height && countInk(box, PAPER) < MAX_TEXTURE_INK * size
}

/** The page divided into squares, with those that are not empty. */
private class InkGrid(page: Pixels, private val size: Int, level: Int) {
    private val columns = (page.width - 1) / size + 1
    private val rows = (page.height - 1) / size + 1
    private val right = page.width
    private val bottom = page.height
    private val hasInk = BooleanArray(columns * rows) { index ->
        val box = boxOf(index)
        page.countInk(box, level) >= MIN_CELL_INK
    }

    fun boxOf(index: Int): Box {
        val left = index % columns * size
        val top = index / columns * size
        return Box(left, top, minOf(left + size, right), minOf(top + size, bottom))
    }

    fun findAreas(): List<List<Int>> {
        val isNew = hasInk.copyOf()
        return hasInk.indices.filter { hasInk[it] }.mapNotNull { start -> if (isNew[start]) collect(start, isNew) else null }
    }

    private fun collect(start: Int, isNew: BooleanArray): List<Int> {
        val area = mutableListOf(start)
        isNew[start] = false
        var next = 0
        while (next < area.size) {
            for (neighbour in neighbours(area[next++])) {
                if (isNew[neighbour]) {
                    isNew[neighbour] = false
                    area += neighbour
                }
            }
        }
        return area
    }

    private fun neighbours(index: Int): List<Int> =
        (index / columns - REACH..index / columns + REACH).filter { it in 0 until rows }.flatMap { row ->
            (index % columns - REACH..index % columns + REACH).filter { it in 0 until columns }.map { row * columns + it }
        }
}

private fun Pixels.level(x: Int, y: Int): Int = CHANNELS.minOf { colors[y * width + x].channel(it) }

private fun Pixels.countInk(box: Box, level: Int): Int =
    (box.top until box.bottom).sumOf { y -> (box.left until box.right).count { x -> level(x, y) < level } }

/** Leaves out the blank parts of the cells around the picture. */
private fun Pixels.tightBox(cells: List<Box>, level: Int): Box? {
    val box = cells.enclosing() ?: return null
    val rows = (box.top until box.bottom).filter { y -> (box.left until box.right).any { level(it, y) < level } }
    val columns = (box.left until box.right).filter { x -> (box.top until box.bottom).any { level(x, it) < level } }
    return if (rows.isEmpty()) null else Box(columns.first(), rows.first(), columns.last() + 1, rows.last() + 1)
}

private fun Pixels.isPicture(box: Box): Boolean {
    val edge = maxOf(width, height)
    val inks = (box.top until box.bottom).flatMap { y -> (box.left until box.right).map { level(it, y) } }.filter { it < PAPER }.sorted()
    val ink = inks[(inks.size * INK_PERCENTILE).toInt()]
    val size = maxOf(box.width, box.height)
    return when {
        size < MIN_BULLET * edge -> false
        size < MIN_SIZE * edge -> ink < BULLET_INK
        else -> ink < MAX_PICTURE_INK
    }
}

private fun Pixels.isRemnant(box: Box): Boolean {
    val edge = maxOf(width, height)
    val isBeside = box.left < EDGE_DISTANCE * edge || box.right > width - EDGE_DISTANCE * edge
    val isAboveOrBelow = box.top < EDGE_DISTANCE * edge || box.bottom > height - EDGE_DISTANCE * edge
    val isSparse = countInk(box, PAPER) < MAX_REMNANT_INK * box.width * box.height
    return isBeside && (isSparse || box.width < EDGE_DEPTH * edge && box.height > MIN_REMNANT_LENGTH * box.width) ||
        isAboveOrBelow && (isSparse || box.height < EDGE_DEPTH * edge && box.width > MIN_REMNANT_LENGTH * box.height)
}
