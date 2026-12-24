package io.hildebrandt.slopscanner.recognition

import kotlin.math.abs

/** How many rows at the top and bottom of a page can belong to its margins. */
private const val MAX_ROWS = 3
private const val MIN_LETTERS = 3

/** "Page 1 of 3" can stand next to a footer of many lines, within this share of the page height. */
private const val MARGIN = 0.15

/** Running titles are short and stand at the same height on neighbouring pages, relative to the page. */
private const val MAX_TITLE_LENGTH = 60
private const val MAX_TITLE_OFFSET = 0.025

/** A running title keeps more distance to the text than its lines do to each other. */
private const val MIN_TITLE_GAP = 1.3

/** The printed [number] of a page and the [lines] around its text that do not belong to it. */
class PageMargins(val number: Int? = null, val lines: Set<TextLine> = emptySet())

/**
 * Finds the page numbers and running titles of a document by comparing its pages. Pages that have not
 * been read are null. The first page keeps its titles, because they tell what the document is.
 */
fun findMargins(pages: List<PageReading?>): List<PageMargins> {
    val edges = pages.map { page -> page?.takeUnless { it.isHandwritten }?.let(::PageEdges) }
    return edges.mapIndexed { index, page ->
        if (page == null) return@mapIndexed PageMargins()
        val neighbours = listOfNotNull(edges.getOrNull(index - 1)?.let { it to -1 }, edges.getOrNull(index + 1)?.let { it to 1 })
        val number = page.findNumber(neighbours)
        val titles = if (index == 0) emptySet() else page.findTitles(edges - page, neighbours.map { it.first }, number)
        PageMargins(number?.value, titles + setOfNotNull(number?.line))
    }
}

/** The rows of a page that could belong to its margins, from the outside to the inside. */
private class PageEdges(page: PageReading) {
    private val height = page.size.height
    private val lines = page.blocks.flatten()
    private val marginLines = lines.filter { it.centerY.toDouble() / height !in MARGIN..1 - MARGIN }
    private val rows = lines.toRows()
    private val sides = listOf(rows.take(MAX_ROWS), rows.takeLast(MAX_ROWS).reversed())
    private val numbers = sides.flatMap { it.take(2) }.flatMap { it.numbers }

    /** The usual distance between two rows of text. */
    private val pitch = rows.zipWithNext { a, b -> b.centerY - a.centerY }.sorted().let { it.getOrElse(it.size / 2) { 0 } }

    /** Neighbouring pages have neighbouring numbers. Without them, a number has to stand on its own. */
    fun findNumber(neighbours: List<Pair<PageEdges, Int>>): PageNumber? =
        numbers.find { number -> isConfirmed(number, neighbours) }
            ?: marginLines.mapNotNull { it.pageNumber() }.find { it.isCertain }
            ?: sides.mapNotNull { it.firstOrNull() }.find { it.lines.size == 1 && it.numbers.size == 1 }?.numbers?.first()

    /**
     * Titles are repeated on another page. In a book they can also stand next to the page number, or where
     * the neighbours have theirs.
     */
    fun findTitles(others: List<PageEdges?>, neighbours: List<PageEdges>, number: PageNumber?): Set<TextLine> {
        val isBook = number != null && !number.isCertain && neighbours.any { it.numbers.any { n -> abs(n.value - number.value) == 1 } }
        return sides.indices.flatMap { side ->
            val repeated = sides[side].takeWhile { row -> row.letters.isEmpty() || others.any { it?.repeats(row, side) == true } }
            val isCopy = repeated.size == MAX_ROWS
            when {
                repeated.any { it.letters.isNotEmpty() } && !isCopy -> repeated.flatMap { it.lines }
                isBook && isTitle(sides[side].first(), number, neighbours, side) -> sides[side].first().lines
                else -> emptyList()
            }
        }.toSet()
    }

    private fun isConfirmed(number: PageNumber, neighbours: List<Pair<PageEdges, Int>>) =
        neighbours.any { (page, distance) -> page.numbers.any { it.value == number.value + distance } }

    private fun repeats(row: TextRow, side: Int): Boolean =
        row.letters.length >= MIN_LETTERS && sides[side].any { it.letters == row.letters }

    private fun isTitle(row: TextRow, number: PageNumber?, neighbours: List<PageEdges>, side: Int): Boolean =
        number?.line in row.lines && row.text.length <= MAX_TITLE_LENGTH || neighbours.any { hasTitleLike(it, side) }

    private fun hasTitleLike(other: PageEdges, side: Int): Boolean {
        val own = titlePlace(side) ?: return false
        val theirs = other.titlePlace(side) ?: return false
        return abs(own - theirs) < MAX_TITLE_OFFSET
    }

    /** The height of the outermost row, relative to the page, if it looks like a title. */
    private fun titlePlace(side: Int): Double? {
        val (title, text) = sides[side].take(2).takeIf { it.size == 2 } ?: return null
        val isTitle = title.letters.length >= MIN_LETTERS && title.text.length <= MAX_TITLE_LENGTH &&
            title.text.none { it.isDigit() } && abs(text.centerY - title.centerY) > MIN_TITLE_GAP * pitch
        return if (isTitle) title.centerY.toDouble() / height else null
    }
}
