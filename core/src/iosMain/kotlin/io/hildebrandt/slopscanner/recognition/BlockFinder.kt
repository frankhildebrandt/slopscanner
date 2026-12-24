package io.hildebrandt.slopscanner.recognition

/** How far apart the middles of two lines of a block are at most, and how much their heights differ, as shares of the height. */
private const val MAX_DISTANCE = 1.9
private const val MAX_GROWTH = 1.35

/** How much of the shorter line lies under or above the longer one. */
private const val MIN_OVERLAP = 0.5

/**
 * Puts lines that belong together into blocks, like paragraphs or the cells in a column of a table. Vision only
 * finds lines, but the rest of the app expects blocks.
 */
internal fun findBlocks(lines: List<TextLine>): List<List<TextLine>> {
    val blocks = mutableListOf<MutableList<TextLine>>()
    for (line in lines.sortedBy { it.centerY }) {
        val block = blocks.filter { it.last().isAbove(line) }.maxByOrNull { it.last().centerY }
        if (block != null) block += line else blocks += mutableListOf(line)
    }
    return blocks
}

private fun TextLine.isAbove(next: TextLine): Boolean {
    val (small, large) = minOf(height, next.height) to maxOf(height, next.height)
    val overlap = minOf(right, next.right) - maxOf(left, next.left)
    val distance = next.centerY - centerY
    return distance > small / 2 && distance <= MAX_DISTANCE * small && large <= MAX_GROWTH * small &&
        overlap >= MIN_OVERLAP * minOf(right - left, next.right - next.left)
}
