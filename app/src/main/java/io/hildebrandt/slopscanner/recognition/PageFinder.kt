package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.PaperLight
import io.hildebrandt.slopscanner.page.Pixels
import kotlin.math.abs
import kotlin.math.hypot

private const val MIN_AREA = 0.15
private const val MAX_AREA = 0.95

/** How much of a page has to be bright. The rest may be a picture. */
private const val MIN_FILL = 0.4
private const val MAX_FILL = 1.1

/** How far from an edge, as a share of the photo, the brightness on both sides is compared. */
private const val EDGE_DISTANCE = 0.02
private const val EDGE_SAMPLES = 40
private const val MIN_EDGE_CONTRAST = 25
private const val MIN_SHARP_SHARE = 0.7

/** A point in the photo, or the way between two of them. */
data class Corner(val x: Double, val y: Double) {
    operator fun plus(other: Corner) = Corner(x + other.x, y + other.y)

    operator fun minus(other: Corner) = Corner(x - other.x, y - other.y)

    operator fun times(factor: Double) = Corner(x * factor, y * factor)

    fun distanceTo(other: Corner): Double = hypot(x - other.x, y - other.y)
}

/** The corners of a page, clockwise from the top left. */
data class PageCorners(val corners: List<Corner>) {
    val edges: List<Pair<Corner, Corner>> get() = corners.zip(corners.drop(1) + corners.first())

    val area: Double get() = abs(edges.sumOf { (a, b) -> a.x * b.y - b.x * a.y }) / 2

    /** The same page in a photo of another size. */
    operator fun times(scale: Double) = PageCorners(corners.map { it * scale })
}

/**
 * A page in a photo. If it is crumpled, its corners enclose some of the table, too. In that case [isTable]
 * tells for every pixel of the photo whether it is outside of the paper.
 */
class FoundPage(val outline: PageCorners, val isTable: BooleanArray? = null)

/** Finds the page in a photo. Shadows are removed first, so that it is not cut off where they begin. */
fun findPage(photo: Pixels): FoundPage? = findPage(photo.toWhiteness(PaperLight.measureUncropped(photo)))

/**
 * Finds a bright sheet of paper on a darker surface. Returns null unless all of its edges are clear,
 * because an uncropped photo is better than one that lost text to a shadow. Crumpled paper has no straight
 * edges, so the smallest rectangle around it is taken.
 */
fun findPage(photo: Whiteness): FoundPage? {
    val sheet = photo.largestBrightArea()
    if (sheet.isEmpty()) return null
    return findFlatPage(photo, sheet)?.let { FoundPage(it) } ?: findCrumpledPage(photo, sheet)
}

private fun findFlatPage(photo: Whiteness, sheet: IntArray): PageCorners? {
    fun corner(rank: (x: Int, y: Int) -> Int): Corner =
        sheet.maxBy { rank(it % photo.width, it / photo.width) }
            .let { Corner((it % photo.width).toDouble(), (it / photo.width).toDouble()) }
    val page = PageCorners(
        listOf(corner { x, y -> -x - y }, corner { x, y -> x - y }, corner { x, y -> x + y }, corner { x, y -> y - x }),
    )
    val isPlausible = photo.isPlausibleSize(page) &&
        sheet.size / page.area in MIN_FILL..MAX_FILL &&
        page.edges.all { photo.isSharpEdge(it) }
    return page.takeIf { isPlausible }
}

fun Whiteness.isPlausibleSize(page: PageCorners): Boolean = page.area / (width * height) in MIN_AREA..MAX_AREA

/**
 * A sheet ends abruptly, while a shadow fades. Where the photo itself ends there is nothing to compare. The
 * paper may begin some pixels [inward] of a point on the edge.
 */
fun Whiteness.isSharpEdge(edge: Pair<Corner, Corner>, inward: (Corner) -> Int = { 0 }): Boolean {
    val (start, end) = edge
    val outward = outwardOf(edge)
    val distance = maxOf(width, height) * EDGE_DISTANCE
    val sharp = (1 until EDGE_SAMPLES).count { sample ->
        val point = start + (end - start) * (sample.toDouble() / EDGE_SAMPLES)
        val paper = point - outward * inward(point).toDouble()
        val outside = at(paper + outward * distance)
        val inside = at(paper - outward * distance)
        outside == null || inside == null || inside - outside >= MIN_EDGE_CONTRAST
    }
    return sharp >= MIN_SHARP_SHARE * (EDGE_SAMPLES - 1)
}

/** One pixel away from the page. */
fun outwardOf(edge: Pair<Corner, Corner>): Corner {
    val (start, end) = edge
    return Corner(end.y - start.y, start.x - end.x) * (1 / start.distanceTo(end))
}
