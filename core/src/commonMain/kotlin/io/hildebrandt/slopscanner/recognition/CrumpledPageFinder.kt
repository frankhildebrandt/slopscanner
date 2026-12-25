package io.hildebrandt.slopscanner.recognition

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A sheet with torn corners still fills most of its rectangle, unlike several papers or a bright corner of a table. */
private const val MIN_FILL = 0.75

/** Finds paper without straight edges. The [sheet] is the indices of its pixels. Null unless its outline is sharp. */
fun findCrumpledPage(photo: Whiteness, sheet: IntArray, minArea: Double): FoundPage? {
    val page = smallestRectangle(outermostPoints(sheet, photo.width))
    if (!photo.isPlausibleSize(page, minArea) || sheet.size / page.area < MIN_FILL) return null
    val isPaper = BooleanArray(photo.width * photo.height).also { paper -> sheet.forEach { paper[it] = true } }
    val isSharp = page.edges.all { edge -> photo.isSharpEdge(edge) { photo.stepsToPaper(it, edge, isPaper) } }
    return if (isSharp) FoundPage(page, tableAround(isPaper, photo.width)) else null
}

/** Everything between the paper and the border of the photo. Text is dark as well, but surrounded by paper. */
private fun tableAround(isPaper: BooleanArray, width: Int): BooleanArray {
    val visited = isPaper.copyOf()
    val isTable = BooleanArray(isPaper.size)
    val border = isPaper.indices.filter { it < width || it >= isPaper.size - width || it % width == 0 || it % width == width - 1 }
    for (start in border) {
        if (!visited[start]) collectArea(start, width, visited).forEach { isTable[it] = true }
    }
    return isTable
}

/** The first and the last pixel of every row, which are the only ones that a rectangle can touch. */
private fun outermostPoints(sheet: IntArray, width: Int): List<Corner> {
    val first = IntArray(sheet.max() / width + 1) { width }
    val last = IntArray(first.size) { -1 }
    for (index in sheet) {
        val row = index / width
        first[row] = minOf(first[row], index % width)
        last[row] = maxOf(last[row], index % width)
    }
    return first.indices.filter { last[it] >= 0 }
        .flatMap { row -> listOf(first[row], last[row]).map { Corner(it.toDouble(), row.toDouble()) } }
}

/** Tries all angles in steps of one degree. */
private fun smallestRectangle(points: List<Corner>): PageCorners =
    (-45 until 45).map { rectangleAround(points, it * PI / 180) }.minBy { it.area }

private fun rectangleAround(points: List<Corner>, angle: Double): PageCorners {
    val (cos, sin) = cos(angle) to sin(angle)
    val across = points.map { it.x * cos + it.y * sin }
    val down = points.map { it.y * cos - it.x * sin }
    fun corner(x: Double, y: Double) = Corner(x * cos - y * sin, x * sin + y * cos)
    return PageCorners(
        listOf(
            corner(across.min(), down.min()),
            corner(across.max(), down.min()),
            corner(across.max(), down.max()),
            corner(across.min(), down.max()),
        ),
    )
}

/** How many pixels the paper is away from a point on an edge of the rectangle around it. */
private fun Whiteness.stepsToPaper(point: Corner, edge: Pair<Corner, Corner>, isPaper: BooleanArray): Int {
    val outward = outwardOf(edge)
    return generateSequence(0) { it + 1 }.first { steps ->
        val x = (point.x - outward.x * steps).toInt()
        val y = (point.y - outward.y * steps).toInt()
        steps >= width + height || (x in 0 until width && y in 0 until height && isPaper[y * width + x])
    }
}
