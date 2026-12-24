package io.hildebrandt.slopscanner.recognition

/** Lines are next to each other if their centers differ by less than this share of their height. */
private const val SAME_ROW = 0.7

/** Lines next to each other, such as a page number and a chapter title. */
class TextRow(val lines: List<TextLine>) {
    val centerY: Int = lines.map { it.centerY }.average().toInt()
    val numbers: List<PageNumber> = lines.mapNotNull { it.pageNumber() }

    /** Everything but the page numbers. */
    val text: String = (lines - numbers.map { it.line }.toSet()).joinToString(" ") { it.text }

    /** The text without anything that the recognizer often gets wrong. */
    val letters: String = text.filter { it.isLetter() }.lowercase()
}

/** Puts the lines of a page into rows from top to bottom. */
fun List<TextLine>.toRows(): List<TextRow> {
    val rows = mutableListOf<MutableList<TextLine>>()
    for (line in sortedBy { it.centerY }) {
        val row = rows.lastOrNull()?.takeIf { row ->
            line.centerY - row.first().centerY < SAME_ROW * maxOf(line.height, row.first().height)
        }
        if (row != null) row += line else rows += mutableListOf(line)
    }
    return rows.map { row -> TextRow(row.sortedBy { it.left }) }
}
