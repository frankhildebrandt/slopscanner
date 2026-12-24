package io.hildebrandt.slopscanner.recognition

/** Fewer lines than this next to each other are no columns, but for example an address and a date. */
private const val MIN_LINES = 8

/** A usual line of a column has at least this many letters. The cells of a table are shorter. */
private const val MIN_LETTERS = 12

/** A usual line of a column is at least this long compared to the long ones. That is where this share of the lines ends. */
private const val MIN_FILL = 0.8
private const val LONG_LINES = 0.9

/** What a word that runs across the gap between two columns costs, compared to a line that ends at the gap. */
private const val CROSSING_COST = 6

/** A line that was joined from both columns ends this close to the edges of the text, as a share of its width. */
private const val EDGE = 0.15

/** A gap may lean, so a word can reach into it by this share of the line height. */
private const val OVERLAP = 0.4

/** Where the gap between two columns may be, as shares of the width of the text, and how many places are tried. */
private const val FIRST_PLACE = 0.15
private const val LAST_PLACE = 0.85
private const val PLACES = 150

/** Neighbouring lines from [start] to [end]. The [score] tells how well they respect a gap between two columns. */
private class Run(val start: Int, val end: Int, val score: Int)

/** Two columns of text, which start and end between other lines of the page. */
private class ColumnPair(
    val above: List<TextLine>,
    val left: List<TextLine>,
    val right: List<TextLine>,
    val below: List<TextLine>,
    val score: Int,
)

/**
 * Puts the text of a page with several columns in the order in which it is read. The recognizer sometimes
 * joins two lines next to each other. Such lines are cut. Returns null for a page without columns.
 */
fun sortColumns(blocks: List<List<TextLine>>): List<List<TextLine>>? {
    val parts = blocks.flatten().sortedBy { it.centerY }.separateColumns()
    if (parts.size == 1) return null
    val blockOf = blocks.withIndex().flatMap { (index, block) -> block.flatMap { it.words }.map { it to index } }.toMap()
    return parts.flatMapIndexed { column, lines ->
        lines.map { TextLine(it.words, it.centerY, it.height, column) }.toBlocks { blockOf[it.words.first()] }
    }
}

/** The columns and what is above and below them, in the order in which they are read. */
private fun List<TextLine>.separateColumns(): List<List<TextLine>> {
    val pair = findColumns(this) ?: return listOf(this)
    return listOf(pair.above, pair.left, pair.right, pair.below).filter { it.isNotEmpty() }.flatMap { it.separateColumns() }
}

/** Lines from top to bottom, grouped by the blocks that they were found in. */
private fun List<TextLine>.toBlocks(blockOf: (TextLine) -> Int?): List<List<TextLine>> =
    toRows().flatMap { it.lines }.fold(mutableListOf<MutableList<TextLine>>()) { blocks, line ->
        val open = blocks.lastOrNull()?.takeIf { blockOf(it.last()) == blockOf(line) }
        if (open != null) open += line else blocks += mutableListOf(line)
        blocks
    }

private fun findColumns(lines: List<TextLine>): ColumnPair? {
    if (lines.size < 2 * MIN_LINES) return null
    val left = lines.minOf { it.left }
    val width = lines.maxOf { it.right } - left
    val pairs = (0..PLACES).mapNotNull { place ->
        val share = FIRST_PLACE + (LAST_PLACE - FIRST_PLACE) * place / PLACES
        lines.splitAt((left + share * width).toInt())
    }
    val best = pairs.maxOfOrNull { it.score } ?: return null
    return pairs.filter { it.score == best }.let { it[it.size / 2] }
}

/** Null if there are no columns on both sides of [x]. Lines that reach across it are no sign of any. */
private fun List<TextLine>.splitAt(x: Int): ColumnPair? {
    val run = findRun(x)
    val lines = subList(run.start, run.end)
    val isPair = lines.filter { it.right < x }.isColumn() && lines.filter { it.left > x }.isColumn()
    if (!isPair) return null
    val left = lines.mapNotNull { line -> line.pick { it.centerX < x } }
    val right = lines.mapNotNull { line -> line.pick { it.centerX >= x } }
    return ColumnPair(take(run.start), left, right, drop(run.end), run.score)
}

/** The run of lines that respects a gap at [x] best. */
private fun List<TextLine>.findRun(x: Int): Run {
    val left = minOf { it.left }
    val right = maxOf { it.right }
    val edge = (EDGE * (right - left)).toInt()
    var best = Run(0, 0, 0)
    var start = 0
    var score = 0
    for ((index, line) in withIndex()) {
        score += line.respectFor(x) { it.left < left + edge && it.right > right - edge }
        if (score <= 0) {
            score = 0
            start = index + 1
        }
        if (score > best.score) best = Run(start, index + 1, score)
    }
    return best
}

/** A line that was joined from both columns counts twice. One that ends elsewhere, like a title, does not count at all. */
private fun TextLine.respectFor(x: Int, isJoined: (TextLine) -> Boolean): Int {
    val overlap = (OVERLAP * height).toInt()
    return when {
        words.any { x in it.box.left + overlap..it.box.right - overlap } -> -CROSSING_COST
        x !in left..right -> 1
        isJoined(this) -> 2
        else -> 0
    }
}

private fun List<TextLine>.isColumn(): Boolean {
    if (size < MIN_LINES) return false
    val letters = map { line -> line.text.count { it.isLetter() } }.sorted()
    val widths = map { it.right - it.left }.sorted()
    return letters[size / 2] >= MIN_LETTERS && widths[size / 2] >= MIN_FILL * widths[(size * LONG_LINES).toInt()]
}

private fun TextLine.pick(isPart: (Word) -> Boolean): TextLine? =
    words.filter(isPart).takeIf { it.isNotEmpty() }?.let { TextLine(it, centerY, height) }

private val Word.centerX: Int get() = (box.left + box.right) / 2
