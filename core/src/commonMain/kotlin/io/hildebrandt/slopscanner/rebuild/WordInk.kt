package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.page.BLUE
import io.hildebrandt.slopscanner.page.CHANNELS
import io.hildebrandt.slopscanner.page.GREEN
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.RED
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.page.opaqueColor
import io.hildebrandt.slopscanner.recognition.Box
import kotlin.math.abs

private const val SEARCH_MARGIN = 0.12

/** The accents above the letters are often outside of the box of a word. */
const val ERASED_MARGIN = 0.25

/** How much of a letter the recognizer may have missed, as a share of its height, and how bright the gap next to it is. */
private const val MAX_CUT = 0.6
private const val BLANK = 190
private const val MIN_GAP = 0.1

private const val MIN_CONTRAST = 40
private const val STRONG_PERCENTILE = 0.97
private const val BASELINE_WINDOW = 0.1

/** What has more color than this next to black print has been added with a pen. */
private const val MIN_PEN_TINT = 80

/** Fainter pixels are noise, and only darker ones tell where the letters begin. */
private const val NOISE_LEVEL = 0.2f
private const val LETTER_LEVEL = 0.4f

/** How much of the surroundings has to have the same color. Otherwise the word belongs to a picture. */
private const val MIN_FLAT = 0.7
private const val MAX_FLAT_DIFFERENCE = 40

/** Text with less color than this is meant to be black or gray. */
private const val MAX_TINT = 45

/** The letters of a word: how much ink is in each pixel of the [box] around them, from 0 to 1. */
class WordInk(val box: Box, val coverage: FloatArray, val color: Int, val background: Int) {
    /** The row that most letters stand on, which is where the ink ends abruptly. A line below may reach into the box. */
    val baseline: Double
        get() {
            val rows = coverage.asList().chunked(box.width) { it.sum() }
            val window = (box.height * BASELINE_WINDOW).toInt().coerceAtLeast(1)
            val padded = rows + List(window) { 0f }
            val steps = padded.windowed(2 * window) { it.take(window).sum() - it.drop(window).sum() }
            return (box.top + window + (steps.indices.maxByOrNull { steps[it] } ?: rows.size)).toDouble()
        }
}

/** Looks at the letters in a [word]. Null if there are none or if they are part of a picture. */
fun Pixels.inkOf(word: Box): WordInk? {
    val area = areaOf(word).within(this)
    if (area.width < 2 || area.height < 2) return null
    val border = area.border().map { (x, y) -> colors[y * width + x] }
    val background = border.medianColor()
    if (border.count { it.distanceTo(background) < MAX_FLAT_DIFFERENCE } < MIN_FLAT * border.size) return null

    val inside = IntArray(area.width * area.height) { colors[(area.top + it / area.width) * width + area.left + it % area.width] }
    val distances = IntArray(inside.size) { inside[it].distanceTo(background) }
    val strong = distances.sortedArray()[(distances.size * STRONG_PERCENTILE).toInt()]
    if (strong < MIN_CONTRAST) return null
    val coverage = FloatArray(inside.size) { index -> (distances[index].toFloat() / strong).coerceAtMost(1f).takeIf { it >= NOISE_LEVEL } ?: 0f }
    val letters = coverage.indices.filter { coverage[it] >= LETTER_LEVEL }
    val columns = letters.minOf { it % area.width }..letters.maxOf { it % area.width }
    val rows = letters.first() / area.width..letters.last() / area.width
    return WordInk(
        box = Box(area.left + columns.first, area.top + rows.first, area.left + columns.last + 1, area.top + rows.last + 1),
        coverage = rows.flatMap { y -> columns.map { x -> coverage[y * area.width + x] } }.toFloatArray(),
        color = inside.filterIndexed { index, _ -> distances[index] >= strong }.medianColor(),
        background = background,
    )
}

/** Fills the [place] of a word with what is around it. A colored mark over black print stays. */
fun Pixels.erase(place: Box, ink: WordInk) {
    for (y in place.top.coerceAtLeast(0) until place.bottom.coerceAtMost(height)) {
        for (x in place.left.coerceAtLeast(0) until place.right.coerceAtMost(width)) {
            val index = y * width + x
            if (!ink.color.isGray() || colors[index].tint < MIN_PEN_TINT) colors[index] = ink.background
        }
    }
}

/** Fills the place of a [word] with the color around it, even if it is a part of a picture. */
fun Pixels.wipe(word: Box) {
    val (left, _, right, _) = areaOf(word).within(this)
    val place = word.grown(ERASED_MARGIN).copy(left = left, right = right).within(this)
    if (place.width < 1 || place.height < 1) return
    val background = place.border().map { (x, y) -> colors[y * width + x] }.medianColor()
    for (y in place.top until place.bottom) colors.fill(background, y * width + place.left, y * width + place.right)
}

/** The word up to the gaps next to it, because the recognizer sometimes cuts through a letter or takes one from the next word. */
private fun Pixels.areaOf(word: Box): Box {
    val grown = word.grown(SEARCH_MARGIN)
    val rows = grown.top.coerceAtLeast(0) until grown.bottom.coerceAtMost(height)
    fun isBlank(x: Int) = x !in 0 until width || rows.none { y -> CHANNELS.minOf { colors[y * width + x].channel(it) } < BLANK }
    val reach = (word.height * MAX_CUT).toInt()
    val gap = (word.height * MIN_GAP).toInt()
    val nearest = (0..reach).flatMap { listOf(it, -it) }
    val left = nearest.map { word.left - it }.firstOrNull { x -> (x - gap..x).all(::isBlank) } ?: grown.left
    val right = nearest.map { word.right + it }.firstOrNull { x -> (x..x + gap).all(::isBlank) } ?: grown.right
    return Box(left, grown.top, right + 1, grown.bottom)
}

private fun Box.within(page: Pixels) =
    Box(left.coerceAtLeast(0), top.coerceAtLeast(0), right.coerceAtMost(page.width), bottom.coerceAtMost(page.height))

private fun Box.border(): List<Pair<Int, Int>> =
    (left until right).flatMap { listOf(it to top, it to bottom - 1) } + (top until bottom).flatMap { listOf(left to it, right - 1 to it) }

private fun Int.distanceTo(other: Int): Int {
    fun difference(channel: Int) = abs(channel(channel) - other.channel(channel))
    return maxOf(difference(RED), difference(GREEN), difference(BLUE))
}

private fun List<Int>.medianColor(): Int {
    val (red, green, blue) = CHANNELS.map { channel -> map { it.channel(channel) }.sorted()[size / 2] }
    return opaqueColor(red, green, blue)
}

fun Int.isGray(): Boolean = tint < MAX_TINT

private val Int.tint: Int get() = CHANNELS.maxOf { channel(it) } - CHANNELS.minOf { channel(it) }
