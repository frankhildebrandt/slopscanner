package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.CHANNELS
import io.hildebrandt.slopscanner.page.PaperLight
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.page.isDarkBoard
import kotlin.math.abs
import kotlin.math.roundToInt

/** Smaller things, as a share of the photo, may be something else on a wall or a table, like a keyboard. */
private const val MIN_BOARD_AREA = 0.15

/** Dark pixels are at most this bright on a scale to 255, as in the rest of a photo of a blackboard. */
private const val MAX_DARK = 140
private const val SAMPLE_STEP = 7

/** How much darker than the wall a board is at least, on the same scale. */
private const val MIN_DARKNESS = 70

/** As shares of how dark and how large a board is: the darkness of a frame around it, and what is left without that frame. */
private const val MAX_FRAME_DARKNESS = 0.8
private const val MIN_BOARD_INSIDE = 0.85

/** The size in which a board is looked at. */
private const val SAMPLE_WIDTH = 400
private const val SAMPLE_HEIGHT = 300

/** What is left of a board between its writing, as a share of the area between its corners. */
private const val MIN_BOARD_FILL = 0.75

/**
 * As shares of the longer edge of the photo: how thick the frame of a whiteboard is at least, and how far away from the
 * board it is looked for. The lines around a box on paper are thinner.
 */
private const val MIN_FRAME = 0.005
private const val MAX_FRAME = 0.03
private const val MIN_FRAME_CONTRAST = 25
private const val EDGE_SAMPLES = 40
private const val MIN_FRAMED_SHARE = 0.75

/** Nearly all writing has to be on the board. Otherwise it is a box on a page that fills the photo. */
private const val MIN_WRITING_ON_BOARD = 0.95
private const val MIN_WRITING_CONTRAST = 40

/** The writing around a board is looked for in squares of so many pixels, but not this close to it, as a share of its size. */
private const val CELL = 8
private const val BESIDE = 0.08

/** Finds a blackboard on a brighter wall. */
internal fun findDarkBoard(photo: Pixels): FoundPage? {
    val samples = photo.colors.indices step SAMPLE_STEP
    val dark = samples.count { index -> CHANNELS.maxOf { photo.colors[index].channel(it) } <= MAX_DARK }
    if (dark < MIN_BOARD_AREA * samples.count()) return null
    return photo.darkAreas()
        .firstOrNull { photo.cutRoughly(it).isDarkBoard() && photo.hasNoPrintAround(it) }
        ?.let { FoundPage(it, isDark = true) }
}

/**
 * The outlines of everything that is dark and has four sharp edges. In the light of the wall a shadow does not matter, but
 * the wall may also be too colorful or too dark to tell the light.
 */
private fun Pixels.darkAreas(): Sequence<PageCorners> = sequence {
    val inLight = toDarkness(PaperLight.measureUncropped(this@darkAreas))
    val threshold = inLight.threshold()
    yieldAll(inLight.outlinesAbove(threshold))
    if (threshold > MIN_DARKNESS) yieldAll(inLight.outlinesAbove(MIN_DARKNESS))
    val plain = toDarkness(light = null)
    val plainThreshold = plain.threshold()
    yieldAll(plain.outlinesAbove(plainThreshold))
    yieldAll(plain.outlinesAbove(plain.threshold(above = plainThreshold)))
}

private fun Whiteness.outlinesAbove(threshold: Int): Sequence<PageCorners> =
    brightAreas((MIN_BOARD_AREA * MIN_BOARD_FILL * width * height).toInt(), threshold).mapNotNull { area ->
        findFlatPage(this, area, MIN_BOARD_AREA)?.let { withoutFrame(area, it) }
    }

/** A frame that is neither bright nor dark may be a part of the [area] at first, but it is not as dark as most of it. */
private fun Whiteness.withoutFrame(area: IntArray, outline: PageCorners): PageCorners {
    val board = IntArray(area.size) { this[area[it]] }.apply { sort() }[area.size / 2]
    return brightAreas((MIN_BOARD_FILL * area.size).toInt(), (MAX_FRAME_DARKNESS * board).toInt())
        .mapNotNull { findFlatPage(this, it, MIN_BOARD_AREA) }
        .firstOrNull { it.area >= MIN_BOARD_INSIDE * outline.area } ?: outline
}

/** Finds a whiteboard on a white wall, which only its frame sets apart. */
internal fun findWhiteboard(photo: Pixels, whiteness: Whiteness): FoundPage? = whiteness
    .brightAreas((MIN_BOARD_AREA * MIN_BOARD_FILL * whiteness.width * whiteness.height).toInt(), whiteness.usualPaper() - MIN_FRAME_CONTRAST)
    .filter { area ->
        val outline = whiteness.cornersOf(area)
        whiteness.isPlausibleSize(outline, MIN_BOARD_AREA) && area.size >= MIN_BOARD_FILL * outline.area &&
            outline.edges.all { whiteness.isFramed(it) } && photo.hasNoPrintAround(outline)
    }
    .maxByOrNull { it.size }
    ?.let { FoundPage(whiteness.cornersOf(it)) }

/** The whiteness that most of the bright pixels have. A frame may be hardly darker, so everything below it has to count. */
private fun Whiteness.usualPaper(): Int {
    val threshold = threshold()
    val sorted = IntArray(width * height, ::get).apply { sort() }
    val firstBright = sorted.indexOfFirst { it > threshold }.coerceAtLeast(0)
    return sorted[(firstBright + sorted.size) / 2]
}

/** Whether something darker runs along the outside of an edge and ends again, so that it is no thin line. */
private fun Whiteness.isFramed(edge: Pair<Corner, Corner>): Boolean {
    val (start, end) = edge
    val outward = outwardOf(edge)
    val size = maxOf(width, height)
    val framed = (1 until EDGE_SAMPLES).count { sample ->
        val point = start + (end - start) * (sample.toDouble() / EDGE_SAMPLES)
        val board = at(point - outward * (MAX_FRAME * size)) ?: return@count false
        val frame = (0..(MAX_FRAME * size).roundToInt()).count { distance ->
            at(point + outward * distance.toDouble())?.let { board - it >= MIN_FRAME_CONTRAST } == true
        }
        frame >= MIN_FRAME * size
    }
    return framed >= MIN_FRAMED_SHARE * (EDGE_SAMPLES - 1)
}

/** A page with a box that looks like a board has dark print around it, too. A wall has next to nothing. */
private fun Pixels.hasNoPrintAround(board: PageCorners): Boolean {
    val middle = board.corners.reduce(Corner::plus) * (1.0 / board.corners.size)
    val surroundings = PageCorners(board.corners.map { middle + (it - middle) * (1 + 2 * BESIDE) })
    var onBoard = 0
    var around = 0
    for (top in 0..height - CELL step CELL) for (left in 0..width - CELL step CELL) {
        val center = Corner(left + CELL / 2.0, top + CELL / 2.0)
        val isOnBoard = center in board
        if (!isOnBoard && center in surroundings) continue
        val levels = IntArray(CELL * CELL) { colors[(top + it / CELL) * width + left + it % CELL].brightness() }.sortedArray()
        val paper = levels[levels.size / 2]
        val writing = levels.count { if (isOnBoard) abs(it - paper) > MIN_WRITING_CONTRAST else it < paper - MIN_WRITING_CONTRAST }
        if (isOnBoard) onBoard += writing else around += writing
    }
    return onBoard >= MIN_WRITING_ON_BOARD * (onBoard + around) && onBoard > 0
}

/** What is between the corners, without blending any pixels. */
private fun Pixels.cutRoughly(corners: PageCorners): Pixels = Pixels(
    SAMPLE_WIDTH, SAMPLE_HEIGHT,
    corners.places(SAMPLE_WIDTH, SAMPLE_HEIGHT)
        .map { (x, y) -> colors[y.toInt().coerceIn(0, height - 1) * width + x.toInt().coerceIn(0, width - 1)] }.toIntArray(),
)
