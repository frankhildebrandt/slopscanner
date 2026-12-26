package io.hildebrandt.slopscanner.route

/** The lengths of a step to the side, across and like a knight in chess, which come close to the real distance. */
private const val STRAIGHT = 1f
private const val DIAGONAL = 1.4f
private const val KNIGHT = 2.1969f

private const val FAR = 1e9f

/** The neighbours that come earlier when going through a grid row by row. The others are opposite to them. */
private class Step(val x: Int, val y: Int, val length: Float)

private val EARLIER = listOf(
    Step(-1, 0, STRAIGHT), Step(0, -1, STRAIGHT), Step(-1, -1, DIAGONAL), Step(1, -1, DIAGONAL),
    Step(-1, -2, KNIGHT), Step(1, -2, KNIGHT), Step(-2, -1, KNIGHT), Step(2, -1, KNIGHT),
)

/** How far each cell of a grid is from the nearest one that [isTarget], in cells. */
internal fun distancesTo(width: Int, height: Int, checkActive: () -> Unit = {}, isTarget: (Int) -> Boolean): FloatArray {
    val distances = FloatArray(width * height) { if (isTarget(it)) 0f else FAR }
    for (y in 0 until height) {
        checkActive()
        for (x in 0 until width) distances.relax(x, y, width, height, direction = 1)
    }
    for (y in height - 1 downTo 0) {
        checkActive()
        for (x in width - 1 downTo 0) distances.relax(x, y, width, height, direction = -1)
    }
    return distances
}

private fun FloatArray.relax(x: Int, y: Int, width: Int, height: Int, direction: Int) {
    val index = y * width + x
    var best = this[index]
    for (step in EARLIER) {
        val nearX = x + step.x * direction
        val nearY = y + step.y * direction
        if (nearX in 0 until width && nearY in 0 until height) best = minOf(best, this[nearY * width + nearX] + step.length)
    }
    this[index] = best
}
