package io.hildebrandt.slopscanner.page

/** How bright each pixel is compared to blank paper, row by row. */
class PaperShares(val width: Int, val values: FloatArray) {
    val height: Int = values.size / width
}

fun Pixels.toPaperShares(light: PaperLight): PaperShares {
    val shares = FloatArray(colors.size)
    parallelRows(height) { rows ->
        val paper = FloatArray(width * CHANNELS.size)
        for (y in rows) {
            light.readRow(y, width, paper)
            for (x in 0 until width) {
                val pixel = x * CHANNELS.size
                shares[y * width + x] = colors[y * width + x].brightness() / brightness(paper[pixel], paper[pixel + 1], paper[pixel + 2])
            }
        }
    }
    return PaperShares(width, shares)
}
