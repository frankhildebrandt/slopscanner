package io.hildebrandt.slopscanner.recognition

import kotlin.math.abs
import kotlin.math.hypot

private const val MIN_AREA = 0.15
private const val MAX_AREA = 0.95
private const val MIN_FILL = 0.7
private const val MAX_FILL = 1.1

/** How far from an edge, as a share of the photo, the brightness on both sides is compared. */
private const val EDGE_DISTANCE = 0.02
private const val EDGE_SAMPLES = 40
private const val MIN_EDGE_CONTRAST = 25
private const val MIN_SHARP_SHARE = 0.7

/** The whiteness of every pixel from 0 to 255, row by row. */
class Whiteness(val width: Int, val height: Int, private val values: IntArray) {
    operator fun get(index: Int): Int = values[index]

    fun at(x: Double, y: Double): Int? =
        if (x < 0 || y < 0 || x >= width || y >= height) null else values[y.toInt() * width + x.toInt()]

    /** The value that best separates a dark from a bright group of pixels (Otsu's method). */
    fun threshold(): Int {
        val histogram = IntArray(256).also { counts -> values.forEach { counts[it]++ } }
        val total = histogram.withIndex().sumOf { (value, count) -> value.toDouble() * count }
        var darkCount = 0
        var darkSum = 0.0
        return histogram.indices.maxBy { value ->
            darkCount += histogram[value]
            darkSum += value.toDouble() * histogram[value]
            val brightCount = values.size - darkCount
            if (darkCount == 0 || brightCount == 0) return@maxBy 0.0
            val difference = darkSum / darkCount - (total - darkSum) / brightCount
            darkCount.toDouble() * brightCount * difference * difference
        }
    }
}

data class Corner(val x: Double, val y: Double) {
    fun distanceTo(other: Corner): Double = hypot(x - other.x, y - other.y)
}

/** The corners of a page, clockwise from the top left. */
data class PageCorners(val corners: List<Corner>) {
    val edges: List<Pair<Corner, Corner>> get() = corners.zip(corners.drop(1) + corners.first())

    val area: Double get() = abs(edges.sumOf { (a, b) -> a.x * b.y - b.x * a.y }) / 2
}

/**
 * Finds a bright sheet of paper on a darker surface. Returns null unless all of its edges are clear,
 * because an uncropped photo is better than one that lost text to a shadow.
 */
fun findPage(photo: Whiteness): PageCorners? {
    val sheet = largestBrightArea(photo)
    if (sheet.isEmpty()) return null
    val points = sheet.map { Corner((it % photo.width).toDouble(), (it / photo.width).toDouble()) }
    val page = PageCorners(
        listOf(
            points.minBy { it.x + it.y },
            points.maxBy { it.x - it.y },
            points.maxBy { it.x + it.y },
            points.minBy { it.x - it.y },
        ),
    )
    val isPlausible = page.area / (photo.width * photo.height) in MIN_AREA..MAX_AREA &&
        sheet.size / page.area in MIN_FILL..MAX_FILL &&
        page.edges.all { photo.isSharpEdge(it) }
    return page.takeIf { isPlausible }
}

/** The indices of the most pixels that are bright and connected. */
private fun largestBrightArea(photo: Whiteness): List<Int> {
    val threshold = photo.threshold()
    val visited = BooleanArray(photo.width * photo.height) { photo[it] <= threshold }
    return visited.indices.fold(emptyList()) { largest, start ->
        if (visited[start]) return@fold largest
        val area = collectArea(start, photo.width, visited)
        if (area.size > largest.size) area else largest
    }
}

private fun collectArea(start: Int, width: Int, visited: BooleanArray): List<Int> {
    val area = mutableListOf(start)
    visited[start] = true
    var next = 0
    while (next < area.size) {
        val pixel = area[next++]
        val neighbours = listOfNotNull(
            pixel - width,
            pixel + width,
            (pixel - 1).takeIf { pixel % width > 0 },
            (pixel + 1).takeIf { pixel % width < width - 1 },
        )
        for (neighbour in neighbours) {
            if (neighbour in visited.indices && !visited[neighbour]) {
                visited[neighbour] = true
                area += neighbour
            }
        }
    }
    return area
}

/** A sheet ends abruptly, while a shadow fades. Where the photo itself ends there is nothing to compare. */
private fun Whiteness.isSharpEdge(edge: Pair<Corner, Corner>): Boolean {
    val (start, end) = edge
    val distance = maxOf(width, height) * EDGE_DISTANCE / start.distanceTo(end)
    val outwardX = (end.y - start.y) * distance
    val outwardY = (start.x - end.x) * distance
    val sharp = (1 until EDGE_SAMPLES).count { sample ->
        val x = start.x + (end.x - start.x) * sample / EDGE_SAMPLES
        val y = start.y + (end.y - start.y) * sample / EDGE_SAMPLES
        val outside = at(x + outwardX, y + outwardY)
        val inside = at(x - outwardX, y - outwardY)
        outside == null || inside == null || inside - outside >= MIN_EDGE_CONTRAST
    }
    return sharp >= MIN_SHARP_SHARE * (EDGE_SAMPLES - 1)
}
