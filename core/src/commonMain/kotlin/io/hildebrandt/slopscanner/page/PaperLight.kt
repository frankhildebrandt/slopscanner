package io.hildebrandt.slopscanner.page

private const val SPREAD_ROUNDS = 400

/** Paper with more color than this is meant to be colored. Less comes from the lamp. */
private const val MAX_LAMP_TINT = 1.6f

/** The color that blank paper has at every place of a photographed page, depending on lamps and shadows. */
class PaperLight private constructor(
    private val grid: CellGrid, private val planes: List<FloatArray>, private val paper: BooleanArray,
) {
    /** Finds the photos on the page, given how bright its pixels are in this light. */
    fun findPhotos(shares: PaperShares): PrintedPhotos {
        val light = FloatArray(paper.size) { brightness(planes[0][it], planes[1][it], planes[2][it]) }
        return PrintedPhotos(grid, grid.findPhotoCells(paper, light), shares)
    }

    /** Writes the paper color of a whole row to [target], one channel after another for each pixel. */
    fun readRow(y: Int, width: Int, target: FloatArray) {
        val row = position(y, grid.rows)
        for (x in 0 until width) {
            val column = position(x, grid.columns)
            val left = column.toInt()
            val index = row.toInt() * grid.columns + left
            planes.forEachIndexed { channel, plane ->
                val top = mix(plane[index], plane[index + 1], column - left)
                val bottom = mix(plane[index + grid.columns], plane[index + grid.columns + 1], column - left)
                target[x * planes.size + channel] = mix(top, bottom, row - row.toInt())
            }
        }
    }

    /** The place between the centers of two cells, leaving room for a next cell. */
    private fun position(pixel: Int, count: Int): Float =
        ((pixel + 0.5f) / grid.size - 0.5f).coerceIn(0f, count - 1.001f)

    private fun mix(first: Float, second: Float, share: Float) = first + (second - first) * share

    companion object {
        /** Returns null for a photo that fills the page, because there is no paper to compare with. */
        fun measure(page: Pixels): PaperLight? {
            val grid = page.toCellGrid()
            return grid.findPaper()?.takeIf(grid::isPaperAllAround)?.let { grid.measure(it) }
        }

        /** Goes by white paper only, so that in this light pale boxes, maps and photos are darker than paper. */
        fun measureWhite(page: Pixels): PaperLight? {
            val grid = page.toCellGrid()
            return grid.findWhitePaper()?.let { grid.measure(it) }
        }

        /** Measures the light in a photo that also shows what is around the page. */
        fun measureUncropped(photo: Pixels): PaperLight? {
            val grid = photo.toCellGrid()
            return grid.findPaper()?.let { grid.measure(it) }
        }

        private fun CellGrid.measure(paper: BooleanArray): PaperLight {
            val planes = CHANNELS.indices.map { channel ->
                spread(paper, FloatArray(paper.size) { this[it].levels[channel] })
            }
            return PaperLight(this, if (planes.isTinted()) planes.withoutTint() else planes, paper)
        }

        /** Lets the light of the paper flow into the cells that show something else. */
        private fun CellGrid.spread(paper: BooleanArray, levels: FloatArray): FloatArray {
            val mean = levels.filterIndexed { index, _ -> paper[index] }.average().toFloat()
            val covered = indices.filter { !paper[it] }
            val sources = covered.map { neighbours(it).toIntArray() }
            covered.forEach { levels[it] = mean }
            repeat(SPREAD_ROUNDS) {
                covered.forEachIndexed { place, index -> levels[index] = levels.meanOf(sources[place]) }
            }
            return levels
        }

        private fun FloatArray.meanOf(places: IntArray): Float {
            var sum = 0.0
            for (place in places) sum += this[place]
            return sum.toFloat() / places.size
        }

        private fun List<FloatArray>.isTinted(): Boolean =
            map { it.average() }.let { it.max() > MAX_LAMP_TINT * it.min() }

        private fun List<FloatArray>.withoutTint(): List<FloatArray> {
            val brightest = FloatArray(first().size) { index -> maxOf { it[index] } }
            return map { brightest }
        }
    }
}
