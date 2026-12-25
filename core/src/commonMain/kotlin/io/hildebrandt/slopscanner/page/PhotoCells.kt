package io.hildebrandt.slopscanner.page

/** Maps, boxes and drawings have thin black strokes, but only a photo has whole areas that are darker than this share of the paper. */
private const val DARK = 0.35f
private const val MIN_DARK_CELLS = 0.02

/** Finds the cells of printed photos, given those that show [paper] and the brightness of the [light] in each cell. */
fun CellGrid.findPhotoCells(paper: BooleanArray, light: FloatArray): BooleanArray {
    val photos = BooleanArray(paper.size)
    areasOf(BooleanArray(paper.size) { !paper[it] })
        .filter { area -> area.count { this[it].brightness < DARK * light[it] } > MIN_DARK_CELLS * area.size }
        .flatten()
        .forEach { photos[it] = true }
    return photos
}
