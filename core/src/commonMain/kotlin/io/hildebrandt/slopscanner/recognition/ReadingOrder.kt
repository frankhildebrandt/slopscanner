package io.hildebrandt.slopscanner.recognition

/** How much of the height of a line counts. Lines that follow each other may touch or overlap a little if they are tilted. */
private const val CORE = 0.5

/** The space that a block of text takes up on the page. */
private class Place(val block: List<TextLine>) {
    val rows: IntRange = block.minOf { it.centerY - it.halfCore }..block.maxOf { it.centerY + it.halfCore }
    val columns: IntRange = block.minOf { it.left }..block.maxOf { it.right }

    private val TextLine.halfCore: Int get() = (height * CORE / 2).toInt()
}

/**
 * Puts the text of a page without columns in the order in which it is read: from top to bottom, and from left to right where they are next to
 * each other, like an address and a list of dates. Every table becomes a block of its own.
 */
fun List<List<TextLine>>.sortRows(): List<List<TextLine>> {
    val tables = findTables(flatten()).map { it.lines }
    val texts = map { it - tables.flatten().toSet() }.filter { it.isNotEmpty() }
    return (texts + tables.map { it.toList() }).map { Place(it) }.sorted().map { it.block }
}

private fun List<Place>.sorted(): List<Place> {
    val parts = splitAtGaps { it.rows }.takeIf { it.size > 1 } ?: splitAtGaps { it.columns }
    return if (parts.size > 1) parts.flatMap { it.sorted() } else sortedBy { it.rows.first }
}

/** Splits the page wherever no block reaches across. */
private fun List<Place>.splitAtGaps(range: (Place) -> IntRange): List<List<Place>> {
    val parts = mutableListOf<MutableList<Place>>()
    var end = Int.MIN_VALUE
    for (place in sortedBy { range(it).first }) {
        if (range(place).first > end) parts += mutableListOf(place) else parts.last() += place
        end = maxOf(end, range(place).last)
    }
    return parts
}
