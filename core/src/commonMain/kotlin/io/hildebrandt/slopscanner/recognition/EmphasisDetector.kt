package io.hildebrandt.slopscanner.recognition

private const val MIN_LENGTH_FOR_MEDIAN = 3

private val BOLD = Threshold(possible = 1.13, certain = 1.19, minLength = 4)
private val ITALIC = Threshold(possible = 0.15, certain = 0.15, minLength = 5, misleading = "AKMNVWXYZkvwxyz/")

/**
 * Short words are measured less precisely, so on their own they are no proof of emphasis. Letters that are
 * [misleading] do not count, such as those with slanted strokes, which look italic even in upright print.
 */
private class Threshold(val possible: Double, val certain: Double, val minLength: Int, val misleading: String = "") {
    fun isProof(word: Word, value: Double): Boolean =
        value >= certain && word.text.count { it !in misleading } >= minLength
}

/** Recognizes bold words by their stroke width compared to the rest of the page, and italic ones by their slant. */
class EmphasisDetector(private val inks: Map<Word, Ink>) {
    private val usualStroke = inks.filterKeys { it.text.length >= MIN_LENGTH_FOR_MEDIAN }
        .values.map { it.strokeWidth }.sorted().let { it.getOrNull(it.size / 2) }

    /** Returns the words of one line together with their emphasis. */
    fun detect(line: List<Word>): List<Word> {
        val bold = line.findRuns(BOLD) { ink -> usualStroke?.let { ink.strokeWidth / it } }
        val italic = line.findRuns(ITALIC) { ink -> ink.slant }
        return line.mapIndexed { index, word -> word.copy(emphasis = Emphasis(bold[index], italic[index])) }
    }

    /** Marks neighbouring words above the threshold if at least one of them is certain. */
    private fun List<Word>.findRuns(threshold: Threshold, value: (Ink) -> Double?): BooleanArray {
        val values = map { word -> inks[word]?.let(value) ?: 0.0 }
        val marked = BooleanArray(size)
        var start = 0
        while (start < size) {
            var end = start
            while (end < size && values[end] >= threshold.possible) end++
            if ((start until end).any { threshold.isProof(this[it], values[it]) }) marked.fill(true, start, end)
            start = end + 1
        }
        return marked
    }
}
