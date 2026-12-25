package io.hildebrandt.slopscanner.page

/**
 * Gives every pixel the mean color of those up to [radius] pixels above and below it, or beside it if [isUpright] is
 * false. An edge in that direction stays sharp, while texture like the grain of wood or the lines of a map fades.
 */
fun Pixels.blurredAlong(isUpright: Boolean, radius: Int): Pixels {
    val blurred = IntArray(colors.size)
    val step = if (isUpright) width else 1
    parallelRows(height) { rows ->
        for (y in rows) for (x in 0 until width) {
            val place = if (isUpright) y else x
            val last = if (isUpright) height - 1 else width - 1
            val from = maxOf(place - radius, 0) - place
            val to = minOf(place + radius, last) - place
            blurred[y * width + x] = meanColor(y * width + x + from * step, step, to - from + 1)
        }
    }
    return Pixels(width, height, blurred)
}

/** The mean color of [count] pixels that are a [step] apart, beginning at the index [start]. */
private fun Pixels.meanColor(start: Int, step: Int, count: Int): Int {
    var red = 0
    var green = 0
    var blue = 0
    for (index in start until start + count * step step step) {
        red += colors[index].channel(RED)
        green += colors[index].channel(GREEN)
        blue += colors[index].channel(BLUE)
    }
    return opaqueColor(red / count, green / count, blue / count)
}
