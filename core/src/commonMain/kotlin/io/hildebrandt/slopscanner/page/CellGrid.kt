package io.hildebrandt.slopscanner.page

/** The number of cells along the longer edge. A cell is smaller than a soft shadow and wider than a letter. */
private const val CELLS = 90
private const val SAMPLE_STEP = 2

private const val PAPER_PERCENTILE = 0.85
private const val INK_PERCENTILE = 0.5

/** A small square of a page. */
class Cell(red: Int, green: Int, blue: Int, median: Int) {
    /** The color of the bright parts, which is the paper as long as there is any in the cell. */
    val levels = intArrayOf(red, green, blue).map { maxOf(it, 1).toFloat() }

    val brightness = brightness(levels[0], levels[1], levels[2])

    /** The part of each channel in the color. Unlike the brightness, a shadow does not change it. */
    val tint = levels.map { it / levels.sum() }

    /** 1 for an even area, less the more ink or texture there is. */
    val evenness = median / brightness
}

/** A page divided into squares of [size] pixels. */
class CellGrid(val size: Int, val columns: Int, val rows: Int, private val cells: List<Cell>) {
    val indices: IntRange get() = cells.indices

    operator fun get(index: Int): Cell = cells[index]

    fun neighbours(index: Int): List<Int> = listOfNotNull(
        (index - columns).takeIf { it >= 0 },
        (index + columns).takeIf { it < cells.size },
        (index - 1).takeIf { index % columns > 0 },
        (index + 1).takeIf { index % columns < columns - 1 },
    )

    /** Marks the [seeds] and whatever can be reached from them by steps to neighbours for which [isWay] is true. */
    fun follow(seeds: List<Int>, isWay: (from: Int, to: Int) -> Boolean): BooleanArray {
        val reached = BooleanArray(cells.size)
        val open = ArrayDeque(seeds)
        seeds.forEach { reached[it] = true }
        while (open.isNotEmpty()) {
            val from = open.removeFirst()
            for (to in neighbours(from)) {
                if (!reached[to] && isWay(from, to)) {
                    reached[to] = true
                    open += to
                }
            }
        }
        return reached
    }

    /** The connected areas of the cells that are [marked]. */
    fun areasOf(marked: BooleanArray): List<List<Int>> {
        val seen = BooleanArray(cells.size)
        return indices.filter { marked[it] }.mapNotNull { index ->
            if (seen[index]) return@mapNotNull null
            val area = follow(listOf(index)) { _, to -> marked[to] }
            indices.filter { area[it] }.onEach { seen[it] = true }
        }
    }

    /** The cells next to the outermost ones, which may still show a bit of the table. */
    fun margin(): List<Int> = indices.filter {
        val column = it % columns
        val row = it / columns
        column == 1 || row == 1 || column == columns - 2 || row == rows - 2
    }
}

fun Pixels.toCellGrid(): CellGrid {
    val size = maxOf(width, height) / CELLS + 1
    val columns = (width - 1) / size + 1
    val rows = (height - 1) / size + 1
    val cells = arrayOfNulls<Cell>(columns * rows)
    parallelRows(cells.size) { places ->
        for (index in places) cells[index] = measureCell(index % columns * size, index / columns * size, size)
    }
    return CellGrid(size, columns, rows, cells.requireNoNulls().asList())
}

private fun Pixels.measureCell(left: Int, top: Int, size: Int): Cell {
    val channels = List(CHANNELS.size) { Histogram() }
    val brightness = Histogram()
    for (y in top until minOf(top + size, height) step SAMPLE_STEP) {
        for (x in left until minOf(left + size, width) step SAMPLE_STEP) {
            val color = colors[y * width + x]
            CHANNELS.forEachIndexed { index, channel -> channels[index].add(color.channel(channel)) }
            brightness.add(color.brightness().toInt())
        }
    }
    val (red, green, blue) = channels.map { it.percentile(PAPER_PERCENTILE) }
    return Cell(red, green, blue, brightness.percentile(INK_PERCENTILE))
}

private class Histogram {
    private val counts = IntArray(256)
    private var total = 0

    fun add(value: Int) {
        counts[value]++
        total++
    }

    fun percentile(share: Double): Int {
        var remaining = (total * share).toInt()
        return counts.indexOfFirst { count ->
            remaining -= count
            remaining < 0
        }
    }
}
