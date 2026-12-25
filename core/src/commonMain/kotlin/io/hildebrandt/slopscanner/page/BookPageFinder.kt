package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.recognition.PageCorners
import io.hildebrandt.slopscanner.recognition.enclosing
import kotlin.math.abs
import kotlin.math.roundToInt

/** How far an edge may lean because the photo was taken at an angle, as shares of its length. */
private val SLANTS = (0..35).flatMap { listOf(it / 100.0, -it / 100.0) }.distinct()

/**
 * What lies next to the paper differs at least this much from it, as a share of the brighter one, in one of the
 * colors. The edges of other pages are yellowish, and a white table is brighter than old paper.
 */
private const val MIN_DIFFERENCE = 0.1f

/** The part of an edge where that has to be visible. The rest may be hidden, for example by a finger. */
private const val MIN_VISIBLE = 0.7
private const val SAMPLES = 40

/** How far beyond the text an edge has to go on, as a share of the length of the text. A picture ends there. */
private const val BEYOND_TEXT = 0.04

/** The distance between the pixels that are compared. Up to twice as far out the same edge is still visible. */
private const val REACH = 3
private const val SEARCH_DEPTH = 2 * REACH

/** Texture like the lines of a map is no edge, so the colors are blurred along each side by so many pixels. */
private const val BLUR_RADIUS = 4

/** The recognizer may miss a bit of the text, so an edge right next to it is none. */
private const val MIN_MARGIN = 6

/**
 * A letter is folded at its thirds or in its middle, so at least this share of the photo lies beyond a fold. Below a
 * page there is seldom as much of other pages.
 */
private const val MIN_PANEL = 0.25

/**
 * An edge that leans no more than this may reach beside the first lines of a text that leans, too. A steeper one would run
 * through pictures beside a short text.
 */
private const val MAX_LEAN_OF_TEXT = 0.1

/** How far curled paper may reach beyond a straight edge, as a share of the photo, and the part of it that may reach further. */
private const val MAX_BULGE = 0.04
private const val MIN_BULGE = 2
private const val BEYOND_BULGE = 0.05

/** The margin of a page without a visible edge, as a share of the size of its text. */
private const val USUAL_MARGIN = 0.12

/** The side on which a page is bound, where the photo has already been cut. A bit of the fold may still be left. */
enum class Binding { LEFT, RIGHT }

/**
 * Finds the paper of one page in a photo of a book. The search starts at its [words] and ends where the paper
 * does, so that the other pages below it, the cover and the table are left out. The folds of a letter are no edges,
 * even if the light changes there. A page with a [binding] has none. If the table looks like paper, what may be a fold
 * is taken for the end of the page.
 *
 * An edge that cannot be seen is the border of the photo if that [isCropped] to the paper or shows only this
 * page. Otherwise the table is as bright as the page, which then gets a margin like on its other sides. Its top
 * and its bottom run along with the text then, whose [lean] shows the perspective.
 */
fun findBookPage(photo: Pixels, words: List<Box>, lean: TextLean, binding: Binding?, isCropped: Boolean): PageCorners {
    val text = checkNotNull(words.enclosing())
    val (upright, level) = listOf(true, false).map { photo.blurredAlong(it, BLUR_RADIUS) }
    val sides = Side.entries.associateWith { SideView(if (it.isUpright) upright else level, text, words, it) }
    val bound = when (binding) {
        Binding.LEFT -> Side.LEFT
        Binding.RIGHT -> Side.RIGHT
        null -> null
    }
    val outerEdges = listOf(Side.LEFT, Side.RIGHT).associateWith { sides.getValue(it).findEdge(canBeFold = false) }
    val isTableLikePaper = outerEdges.any { (side, edge) -> edge != null && sides.getValue(side).isPaperBeyond(edge) }
    val canBeFolded = binding == null && !isTableLikePaper
    val edges = outerEdges + listOf(Side.TOP, Side.BOTTOM).associateWith { sides.getValue(it).findEdge(canBeFolded) }
    val margin = edges.mapNotNull { (side, edge) -> edge?.takeIf { side != bound }?.let { sides.getValue(side).marginOf(it) } }
        .minOrNull() ?: (USUAL_MARGIN * maxOf(text.width, text.height))
    val lines = edges.mapValues { (side, edge) ->
        val view = sides.getValue(side)
        view.toPhoto(edge ?: if (isCropped || side == bound || bound == null) view.border else view.edgeAt(margin, lean))
    }
    fun corner(first: Side, second: Side) = lines.getValue(first).crossing(lines.getValue(second))
    return PageCorners(
        listOf(corner(Side.TOP, Side.LEFT), corner(Side.TOP, Side.RIGHT), corner(Side.BOTTOM, Side.RIGHT), corner(Side.BOTTOM, Side.LEFT)),
    )
}

/** An edge that is [distance] pixels away from the border of the photo in its middle and leans by [slant]. */
private class Edge(val distance: Double, val slant: Double)

/** The endless line through two points. */
private class Line(val start: Corner, val end: Corner) {
    fun crossing(other: Line): Corner {
        val way = end - start
        val otherWay = other.end - other.start
        val between = other.start - start
        val share = (between.x * otherWay.y - between.y * otherWay.x) / (way.x * otherWay.y - way.y * otherWay.x)
        return start + way * share
    }
}

private val Side.isUpright: Boolean get() = this == Side.LEFT || this == Side.RIGHT

/** Looks at a photo from one side, as if that was the left one. A place is a position along the side and a distance from it. */
private class SideView(private val photo: Pixels, text: Box, words: List<Box>, private val side: Side) {
    private val length = if (side.isUpright) photo.height else photo.width
    private val depth = if (side.isUpright) photo.width else photo.height
    private val along = if (side.isUpright) text.top..text.bottom else text.left..text.right
    private val middle = (along.first + along.last) / 2.0
    private val samples = List(SAMPLES) { along.first + (along.last - along.first) * it / (SAMPLES - 1) }

    /** How far the text is away from the side. */
    private val textDistance = distanceOf(text)

    /** For every slant the distance at which an edge would touch the text. */
    private val limits = SLANTS.associateWith { slant ->
        val obstacles = if (abs(slant) <= MAX_LEAN_OF_TEXT) words else listOf(text)
        obstacles.minOf { box -> distanceOf(box) - maxOf(slant * (startOf(box) - middle), slant * (endOf(box) - middle)) }
    }

    private fun distanceOf(box: Box): Int = when (side) {
        Side.LEFT -> box.left
        Side.TOP -> box.top
        Side.RIGHT -> photo.width - box.right
        Side.BOTTOM -> photo.height - box.bottom
    }

    private fun startOf(box: Box): Int = if (side.isUpright) box.top else box.left

    private fun endOf(box: Box): Int = if (side.isUpright) box.bottom else box.right

    val border = Edge(0.0, 0.0)

    fun marginOf(edge: Edge): Double = limits.getValue(edge.slant) - edge.distance

    /** The edge that keeps this [margin] from the text. */
    fun edgeAt(margin: Double, lean: TextLean): Edge {
        val slant = when (side) {
            Side.TOP -> lean.at(textDistance - margin)
            Side.BOTTOM -> -lean.at(photo.height - textDistance + margin)
            Side.LEFT, Side.RIGHT -> 0.0
        }
        return Edge((textDistance + abs(slant) * (middle - along.first) - margin).coerceAtLeast(0.0), slant)
    }

    /** The first edge outside of the text that is no fold. Null if there is none before the photo ends. */
    fun findEdge(canBeFold: Boolean): Edge? {
        for (distance in limits.values.max().toInt() - MIN_MARGIN downTo REACH) {
            val first = visibleEdges(distance).maxByOrNull(::visibility) ?: continue
            if (canBeFold && distance >= MIN_PANEL * depth && isPaperBeyond(first)) continue
            return (distance downTo distance - SEARCH_DEPTH).flatMap(::visibleEdges).maxBy(::sharpness).aroundBulge()
        }
        return null
    }

    /** Whether only the light seems to change at this edge. */
    fun isPaperBeyond(edge: Edge): Boolean {
        val colors = samples.mapNotNull { edge.colorsAt(it) }
        return colors.count { (inside, outside) -> isSamePaper(inside, outside) } > colors.size / 2
    }

    private fun visibleEdges(distance: Int): List<Edge> = SLANTS
        .filter { distance <= limits.getValue(it) - MIN_MARGIN }
        .map { Edge(distance.toDouble(), it) }
        .filter { visibility(it) >= MIN_VISIBLE && it.goesBeyondText() }

    private fun visibility(edge: Edge): Double = samples.count { edge.isVisibleAt(it) == true } / SAMPLES.toDouble()

    /** How much the colors change right at the edge. That is most where it runs exactly between the paper and the table. */
    private fun sharpness(edge: Edge): Int = samples.sumOf { position ->
        edge.colorsAt(position, reach = 1)?.let { (inside, outside) -> CHANNELS.maxOf { abs(inside.channel(it) - outside.channel(it)) } } ?: 0
    }

    /**
     * The same edge, but so far out that nothing is cut off from paper that is curled. How it curls can only be seen, and
     * corrected later, if all of its real edge is still there.
     */
    private fun Edge.aroundBulge(): Edge {
        val bulges = samples.map { bulgeAt(it) }.sorted()
        val bulge = bulges[((1 - BEYOND_BULGE) * (bulges.size - 1)).toInt()]
        return if (bulge < MIN_BULGE) this else Edge((distance - bulge).coerceAtLeast(0.0), slant)
    }

    /** How many pixels the paper goes on beyond the edge. None if it does not end there, because then the table looks the same. */
    private fun Edge.bulgeAt(position: Int): Int {
        val start = distanceAt(position).roundToInt()
        val paper = colorAt(position, start + REACH) ?: return 0
        val limit = (MAX_BULGE * depth).toInt()
        val bulge = (0..limit).firstOrNull { step ->
            val color = colorAt(position, start - step) ?: return@firstOrNull true
            CHANNELS.any { differ(paper.channel(it), color.channel(it)) }
        }
        return bulge ?: 0
    }

    /** Whether it can be seen on either side of the text, or the photo ends there. */
    private fun Edge.goesBeyondText(): Boolean {
        val reach = ((along.last - along.first) * BEYOND_TEXT).roundToInt()
        return isVisibleAt(along.first - reach) != false || isVisibleAt(along.last + reach) != false
    }

    /** Null outside of the photo. */
    private fun Edge.isVisibleAt(position: Int): Boolean? =
        colorsAt(position)?.let { (inside, outside) -> CHANNELS.any { differ(inside.channel(it), outside.channel(it)) } }

    /** The colors inside and outside of the edge. Null outside of the photo. */
    private fun Edge.colorsAt(position: Int, reach: Int = REACH): Pair<Int, Int>? {
        val distance = distanceAt(position).roundToInt()
        val inside = colorAt(position, distance + reach) ?: return null
        val outside = colorAt(position, distance - reach) ?: return null
        return inside to outside
    }

    private fun differ(a: Int, b: Int): Boolean = abs(a - b) > MIN_DIFFERENCE * maxOf(a, b)

    private fun Edge.distanceAt(position: Int): Double = distance + slant * (position - middle)

    private fun colorAt(position: Int, distance: Int): Int? {
        if (position !in 0 until length || distance !in 0 until depth) return null
        return when (side) {
            Side.LEFT -> photo.colors[position * photo.width + distance]
            Side.TOP -> photo.colors[distance * photo.width + position]
            Side.RIGHT -> photo.colors[(position + 1) * photo.width - 1 - distance]
            Side.BOTTOM -> photo.colors[(photo.height - 1 - distance) * photo.width + position]
        }
    }

    fun toPhoto(edge: Edge): Line = Line(
        place(0.0, edge.distance - edge.slant * middle),
        place(length.toDouble(), edge.distance + edge.slant * (length - middle)),
    )

    private fun place(position: Double, distance: Double): Corner = when (side) {
        Side.LEFT -> Corner(distance, position)
        Side.TOP -> Corner(position, distance)
        Side.RIGHT -> Corner(photo.width - distance, position)
        Side.BOTTOM -> Corner(position, photo.height - distance)
    }
}
