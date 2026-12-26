package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.PaperLight
import io.hildebrandt.slopscanner.page.Pixels
import kotlin.math.abs
import kotlin.math.hypot

/** Anything smaller, as a share of the photo, may just as well be a white box on a page that fills the photo. */
const val MIN_PAGE_AREA = 0.15
private const val MAX_AREA = 0.95

/** How much of a page has to be bright. The rest may be a picture. */
private const val MIN_FILL = 0.4
private const val MAX_FILL = 1.1

/** How far from an edge, as a share of the photo, the brightness on both sides is compared. */
private const val EDGE_DISTANCE = 0.02
private const val EDGE_SAMPLES = 40
private const val MIN_EDGE_CONTRAST = 25
private const val MIN_SHARP_SHARE = 0.7

/** The rest may be something else on the table. */
private const val MIN_TEXT_ON_PAGE = 0.8
private const val MIN_TEXT_CONTRAST = 40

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

    operator fun contains(point: Corner): Boolean = edges.all { (start, end) ->
        (end.x - start.x) * (point.y - start.y) >= (end.y - start.y) * (point.x - start.x)
    }

    /** The same page in a photo of another size. */
    operator fun times(scale: Double) = PageCorners(corners.map { it * scale })

    /** Evenly spread places on the page, row by row. */
    fun places(columns: Int, rows: Int): List<Corner> {
        val (topLeft, topRight, bottomRight, bottomLeft) = corners
        return List(columns * rows) { index ->
            val across = (index % columns + 0.5) / columns
            val down = (index / columns + 0.5) / rows
            val left = topLeft + (bottomLeft - topLeft) * down
            val right = topRight + (bottomRight - topRight) * down
            left + (right - left) * across
        }
    }
}

/**
 * A page in a photo. If it is crumpled, its corners enclose some of the table, too. In that case [isTable]
 * tells for every pixel of the photo whether it is outside of the paper. It [isDark] if it is a blackboard.
 */
class FoundPage(val outline: PageCorners, val isTable: BooleanArray? = null, val isDark: Boolean = false)

/** The whiteness of a photo without its shadows, so that a page is not cut off where they begin. */
fun Pixels.toEvenWhiteness(): Whiteness = toWhiteness(PaperLight.measureUncropped(this))

/** Finds the page or the board in a photo whose [whiteness] is even. */
fun findPage(photo: Pixels, whiteness: Whiteness = photo.toEvenWhiteness(), minArea: Double = MIN_PAGE_AREA): FoundPage? =
    findPage(whiteness, minArea) ?: findPageOnGray(photo.toWhiteness(light = null).withoutFading(), minArea)
        ?: findDarkBoard(photo) ?: findWhiteboard(photo, whiteness)

/**
 * Finds a page on a smooth gray table, which is mistaken for paper in a shadow, so that the page only shows if the shadows
 * are left in. If the table is pale, the text is all that stands out at first, and the page is what stands out of the rest.
 */
private fun findPageOnGray(photo: Whiteness, minArea: Double): FoundPage? {
    fun find(threshold: Int): FoundPage? =
        findPage(photo, minArea, threshold)?.takeIf { photo.surrounds(it.outline) && photo.hasTextOnlyOn(it.outline) }
    val threshold = photo.threshold()
    return find(threshold) ?: find(photo.threshold(above = threshold))
}

/** A shadow with a hard edge reaches the border of the photo, so whatever does may be just the lit part of a page. */
private fun Whiteness.surrounds(page: PageCorners): Boolean {
    val margin = maxOf(width, height) * EDGE_DISTANCE / 2
    return page.corners.all { (x, y) -> x in margin..width - margin && y in margin..height - margin }
}

/** Otherwise it is a white box on a gray page. Text is much darker than most of what is around the box. */
private fun Whiteness.hasTextOnlyOn(page: PageCorners): Boolean {
    val (inside, outside) = (0 until width * height).partition { Corner((it % width).toDouble(), (it / width).toDouble()) in page }
    val table = outside.map(::get).sorted()[outside.size / 2]
    fun List<Int>.countText() = count { this@hasTextOnlyOn[it] < table - MIN_TEXT_CONTRAST }
    val textOnPage = inside.countText()
    return textOnPage >= MIN_TEXT_ON_PAGE * (textOnPage + outside.countText())
}

/**
 * Finds a bright sheet of paper on a darker surface. Returns null unless all of its edges are clear,
 * because an uncropped photo is better than one that lost text to a shadow. Crumpled paper has no straight
 * edges, so the smallest rectangle around it is taken.
 */
fun findPage(photo: Whiteness, minArea: Double = MIN_PAGE_AREA, threshold: Int = photo.threshold()): FoundPage? {
    val sheet = photo.largestBrightArea(threshold)
    if (sheet.isEmpty()) return null
    return findFlatPage(photo, sheet, minArea)?.let { FoundPage(it) } ?: findCrumpledPage(photo, sheet, minArea)
}

/** The four corners of a [sheet], given by the indices of its pixels. Null unless its edges are sharp. */
fun findFlatPage(photo: Whiteness, sheet: IntArray, minArea: Double): PageCorners? {
    val page = photo.cornersOf(sheet)
    val isPlausible = photo.isPlausibleSize(page, minArea) &&
        sheet.size / page.area in MIN_FILL..MAX_FILL &&
        page.edges.all { photo.isSharpEdge(it) }
    return page.takeIf { isPlausible }
}

/** The outermost pixels of a [sheet] with four straight edges, given by its indices. */
fun Whiteness.cornersOf(sheet: IntArray): PageCorners {
    fun corner(rank: (x: Int, y: Int) -> Int): Corner =
        sheet.maxBy { rank(it % width, it / width) }.let { Corner((it % width).toDouble(), (it / width).toDouble()) }
    return PageCorners(
        listOf(corner { x, y -> -x - y }, corner { x, y -> x - y }, corner { x, y -> x + y }, corner { x, y -> y - x }),
    )
}

fun Whiteness.isPlausibleSize(page: PageCorners, minArea: Double): Boolean = page.area / (width * height) in minArea..MAX_AREA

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
