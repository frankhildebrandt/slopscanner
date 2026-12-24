package io.hildebrandt.slopscanner.recognition

/** How far apart the middles of two lines of a block are at most, as a share of their height. */
private const val MAX_DISTANCE = 1.9

/** How much larger the letters of a line may be than those of the line next to it. */
private const val MAX_GROWTH = 1.35

/** How much of the shorter line lies under or above the longer one. */
private const val MIN_OVERLAP = 0.5

/** How much further than its neighbours a line is away if something new begins with it. */
private const val GAP_RATIO = 1.35

/** How far the first line of a paragraph is indented, relative to the height of its letters. */
private val INDENT = 0.7..4.0

/** Lines of prose have at least this many characters. The cells of a table begin anywhere. */
private const val MIN_PROSE_LENGTH = 25

/**
 * Puts lines that belong together into blocks, like paragraphs or the cells in a column of a table. Vision only
 * finds lines, but the rest of the app expects blocks.
 */
internal fun findBlocks(lines: List<TextLine>): List<List<TextLine>> =
    groupLines(lines).flatMap { it.splitAtGaps() }.flatMap { it.splitAtIndents() }

private fun groupLines(lines: List<TextLine>): List<List<TextLine>> {
    val blocks = mutableListOf<MutableList<TextLine>>()
    for (line in lines.sortedBy { it.centerY }) {
        val block = blocks.filter { it.last().isAbove(line) }.maxByOrNull { it.last().centerY }
        if (block != null) block += line else blocks += mutableListOf(line)
    }
    return blocks
}

private fun TextLine.isAbove(next: TextLine): Boolean {
    val overlap = minOf(right, next.right) - maxOf(left, next.left)
    val distance = next.centerY - centerY
    val height = (height + next.height) / 2.0
    return distance > height / 2 && distance <= MAX_DISTANCE * height &&
        maxOf(letterHeight, next.letterHeight) <= MAX_GROWTH * minOf(letterHeight, next.letterHeight) &&
        overlap >= MIN_OVERLAP * minOf(right - left, next.right - next.left)
}

private fun List<TextLine>.splitAtGaps(): List<List<TextLine>> {
    val distances = zipWithNext { line, next -> next.centerY - line.centerY }
    return splitBefore { index ->
        val usual = listOfNotNull(distances.getOrNull(index - 2), distances.getOrNull(index)).minOrNull()
        usual != null && distances[index - 1] > GAP_RATIO * usual
    }
}

private fun List<TextLine>.splitAtIndents(): List<List<TextLine>> {
    if (map { it.text.length }.sorted()[size / 2] < MIN_PROSE_LENGTH) return listOf(this)
    val margin = map { it.left }.sorted()[size / 2]
    return splitBefore { index -> (this[index].left - margin) / this[index].letterHeight in INDENT }
}

/** Starts a new block with every line for whose index [isFirst] is true, unless its lower case letter shows that it goes on. */
private fun List<TextLine>.splitBefore(isFirst: (Int) -> Boolean): List<List<TextLine>> =
    (listOf(0) + (1..lastIndex).filter { isFirst(it) && !this[it].text.first().isLowerCase() } + size).zipWithNext { from, to -> subList(from, to) }
