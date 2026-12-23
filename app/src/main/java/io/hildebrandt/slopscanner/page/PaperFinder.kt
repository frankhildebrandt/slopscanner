package io.hildebrandt.slopscanner.page

import kotlin.math.abs

private const val EVEN = 0.88f
private const val MIN_EVENNESS = 0.6f
private const val MIN_EVEN_CELLS = 20
private const val BRIGHT_PERCENTILE = 0.6
private const val MAX_TINT_DIFFERENCE = 0.1f

/** How much darker than its neighbour a cell may be. Shadows are soft, the edge of a picture is not. */
private const val MAX_DARKENING = 0.75f

/** A document has paper all around. A photo that fills the page does not. */
private const val MIN_PAPER_IN_MARGIN = 0.6

/**
 * Finds the cells that show paper, not a picture or a colored box. Starting at bright, even cells it
 * follows the paper into shadows. Returns null if there is hardly any.
 */
fun CellGrid.findPaper(): BooleanArray? {
    val even = indices.filter { this[it].evenness > EVEN }.sortedBy { this[it].brightness }
    if (even.size < MIN_EVEN_CELLS) return null
    val seeds = even.drop((even.size * BRIGHT_PERCENTILE).toInt())
    val tint = CHANNELS.indices.map { channel -> seeds.map { this[it].tint[channel] }.sorted()[seeds.size / 2] }
    val paper = BooleanArray(indices.count())
    val open = ArrayDeque(seeds.filter { this[it].hasTint(tint) })
    open.forEach { paper[it] = true }
    while (open.isNotEmpty()) {
        val index = open.removeFirst()
        for (next in neighbours(index)) {
            if (!paper[next] && this[next].hasTint(tint) && this[next].continues(this[index])) {
                paper[next] = true
                open += next
            }
        }
    }
    return paper
}

fun CellGrid.isPaperAllAround(paper: BooleanArray): Boolean =
    margin().let { cells -> cells.count { paper[it] } >= MIN_PAPER_IN_MARGIN * cells.size }

private fun Cell.hasTint(expected: List<Float>): Boolean =
    tint.zip(expected).all { (actual, share) -> abs(actual / share - 1) < MAX_TINT_DIFFERENCE }

private fun Cell.continues(neighbour: Cell): Boolean =
    evenness > MIN_EVENNESS && brightness > MAX_DARKENING * neighbour.brightness
