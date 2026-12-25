package io.hildebrandt.slopscanner.capture

import io.hildebrandt.slopscanner.page.CHANNELS
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.recognition.MIN_PAGE_AREA
import io.hildebrandt.slopscanner.recognition.PageCorners
import io.hildebrandt.slopscanner.recognition.findPage
import io.hildebrandt.slopscanner.recognition.toEvenWhiteness

/** Closer to the border of the picture than this, as a share of its size, a page probably goes on outside of it. */
private const val BORDER = 0.012

/** A page is seen long before it is large enough, so that the user can be asked to come closer. */
private const val MIN_AREA = 0.03

private const val MIN_WIDE_RATIO = 1.2
private const val MAX_EDGE_RATIO = 1.2

private const val COLUMNS = 48
private const val ROWS = 64
private const val BLOWN_OUT = 250
private const val MAX_MEDIAN_AROUND_REFLECTION = 225
private const val MIN_REFLECTION = 0.015

/** A page with its [corners] as shares of the width and the height of the picture. */
internal class SeenPage(val corners: PageCorners, val imprint: Imprint, val isWide: Boolean, val isSlanted: Boolean, val hasReflection: Boolean) {
    private val across = corners.corners.map { it.x }
    private val down = corners.corners.map { it.y }

    /** How much of the picture the page takes up in the direction that leaves less room. */
    val fill: Double get() = maxOf(across.max() - across.min(), down.max() - down.min())

    /** Whether the page can be cut out of a photo that looks like this. */
    val isFoundInPhoto: Boolean get() = corners.area >= MIN_PAGE_AREA

    val isCutOff: Boolean get() = (across + down).any { it < BORDER || it > 1 - BORDER }

    /** How far the corner that has moved the most is away from where it was. */
    fun distanceTo(other: SeenPage): Double = corners.corners.zip(other.corners.corners).maxOf { (a, b) -> a.distanceTo(b) }
}

/** Finds the page the same way as it is cut out of the photo later, but also if it is still too small for that. */
internal fun Pixels.seePage(): SeenPage? {
    val whiteness = toEvenWhiteness()
    val outline = findPage(this, whiteness, MIN_AREA)?.outline ?: return null
    val places = outline.places(COLUMNS, ROWS)
    return SeenPage(
        corners = PageCorners(outline.corners.map { Corner(it.x / width, it.y / height) }),
        imprint = Imprint(places.map { whiteness.at(it) ?: 0 }, COLUMNS),
        isWide = outline.isWide(),
        isSlanted = outline.isSlanted(),
        hasReflection = hasReflection(places),
    )
}

/** Evenly spread places on the page, row by row. */
private fun PageCorners.places(columns: Int, rows: Int): List<Corner> {
    val (topLeft, topRight, bottomRight, bottomLeft) = corners
    return List(columns * rows) { index ->
        val across = (index % columns + 0.5) / columns
        val down = (index / columns + 0.5) / rows
        val left = topLeft + (bottomLeft - topLeft) * down
        val right = topRight + (bottomRight - topRight) * down
        left + (right - left) * across
    }
}

private fun PageCorners.edgeLengths(): List<Double> = edges.map { (start, end) -> start.distanceTo(end) }

private fun PageCorners.isWide(): Boolean {
    val (top, right, bottom, left) = edgeLengths()
    return top + bottom > MIN_WIDE_RATIO * (left + right)
}

/** Opposite edges have the same length only if they are equally far away. */
private fun PageCorners.isSlanted(): Boolean {
    val (top, right, bottom, left) = edgeLengths()
    return maxOf(top / bottom, bottom / top, left / right, right / left) > MAX_EDGE_RATIO
}

/** Where a lamp is reflected there is nothing left but white, while the paper around it is darker. */
private fun Pixels.hasReflection(places: List<Corner>): Boolean {
    val levels = places.map { place -> darkestChannel(place) }
    val median = levels.sorted()[levels.size / 2]
    return median < MAX_MEDIAN_AROUND_REFLECTION && levels.count { it >= BLOWN_OUT } > MIN_REFLECTION * levels.size
}

private fun Pixels.darkestChannel(place: Corner): Int {
    val x = place.x.toInt().coerceIn(0, width - 1)
    val y = place.y.toInt().coerceIn(0, height - 1)
    return CHANNELS.minOf { colors[y * width + x].channel(it) }
}
