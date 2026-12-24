package io.hildebrandt.slopscanner.page

/** The distance in pixels between places at which the shift is calculated. In between it is interpolated. */
private const val STEP = 16

private val OUTSIDE = opaqueColor(0, 0, 0)

/** Takes every pixel from where the bends have moved it to. Outside of the page it is black, like a table. */
fun Pixels.shift(horizontal: Bend?, vertical: Bend?): Pixels {
    val shiftX = ShiftMap(this) { x, y -> horizontal?.at(y, x) ?: 0.0 }
    val shiftY = ShiftMap(this) { x, y -> vertical?.at(x, y) ?: 0.0 }
    val shifted = IntArray(colors.size)
    parallelRows(height) { rows ->
        for (y in rows) for (x in 0 until width) shifted[y * width + x] = colorAt(x + shiftX.at(x, y), y + shiftY.at(x, y))
    }
    return Pixels(width, height, shifted)
}

private class ShiftMap(page: Pixels, shift: (Double, Double) -> Double) {
    private val columns = page.width / STEP + 2
    private val shifts = FloatArray(columns * (page.height / STEP + 2)) {
        shift((it % columns * STEP).toDouble(), (it / columns * STEP).toDouble()).toFloat()
    }

    fun at(x: Int, y: Int): Float {
        val index = y / STEP * columns + x / STEP
        val shareX = x % STEP / STEP.toFloat()
        val top = shifts[index] + (shifts[index + 1] - shifts[index]) * shareX
        val bottom = shifts[index + columns] + (shifts[index + columns + 1] - shifts[index + columns]) * shareX
        return top + (bottom - top) * (y % STEP) / STEP
    }
}

/** Mixes the four pixels around a place. */
private fun Pixels.colorAt(x: Float, y: Float): Int {
    if (x < 0 || y < 0 || x >= width - 1 || y >= height - 1) return OUTSIDE
    val index = y.toInt() * width + x.toInt()
    val shareX = x - x.toInt()
    val shareY = y - y.toInt()
    fun mix(channel: Int): Int {
        fun mixRow(start: Int) = colors[start].channel(channel) * (1 - shareX) + colors[start + 1].channel(channel) * shareX
        return (mixRow(index) * (1 - shareY) + mixRow(index + width) * shareY + 0.5f).toInt()
    }
    return opaqueColor(mix(RED), mix(GREEN), mix(BLUE))
}
