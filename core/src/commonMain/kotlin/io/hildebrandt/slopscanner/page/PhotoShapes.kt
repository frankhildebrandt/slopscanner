package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box

/** Fewer cells across are a frame, a shadow or some letters. */
private const val MIN_CELLS_ACROSS = 3

/** The part of a shape that has to be filled. Cells at the edge of a photo may count as paper. */
private const val MIN_FILLED = 0.9
private const val MIN_FILLED_ROUND = 0.65

/** Cells that do not belong to a photo count so many times as much as those that do. */
private const val GAP_PENALTY = 10

/** A rectangle, or if it [isRound] the ellipse within it. */
class PhotoShape(val box: Box, val isRound: Boolean) {
    val columns: IntRange = box.left until box.right
    val rows: IntRange = box.top until box.bottom

    fun contains(x: Int, y: Int): Boolean = x in columns && y in rows && (!isRound || isInEllipse(x, y))

    private fun isInEllipse(x: Int, y: Int): Boolean {
        val across = (2 * x + 1 - box.left - box.right).toDouble() / box.width
        val down = (2 * y + 1 - box.top - box.bottom).toDouble() / box.height
        return across * across + down * down <= 1
    }
}

/**
 * Photos are printed as rectangles or circles. Finds those that make up the cells marked in [photos], in units of cells,
 * the largest area first. If photos overlap, they are taken apart into rectangles.
 */
fun CellGrid.findPhotoShapes(photos: BooleanArray): List<PhotoShape> {
    val open = photos.copyOf()
    val shapes = mutableListOf<PhotoShape>()
    while (true) {
        val area = areasOf(open).maxByOrNull { it.size } ?: return shapes
        val shape = shapeOf(area, photos)
        if (minOf(shape.box.width, shape.box.height) >= MIN_CELLS_ACROSS) shapes += shape
        area.filter { it % columns in shape.columns && it / columns in shape.rows }.forEach { open[it] = false }
    }
}

private fun CellGrid.shapeOf(area: List<Int>, photos: BooleanArray): PhotoShape {
    val box = Box(area.minOf { it % columns }, area.minOf { it / columns }, area.maxOf { it % columns } + 1, area.maxOf { it / columns } + 1)
    val ellipse = PhotoShape(box, isRound = true)
    val shared = area.count { ellipse.contains(it % columns, it / columns) }
    val roundness = shared.toDouble() / (area.size + indices.count { ellipse.contains(it % columns, it / columns) } - shared)
    val squareness = area.size.toDouble() / (box.width * box.height)
    return when {
        roundness >= MIN_FILLED_ROUND && roundness > squareness -> ellipse
        squareness >= MIN_FILLED -> PhotoShape(box, isRound = false)
        else -> PhotoShape(findRectangleIn(area, photos), isRound = false)
    }
}

private fun CellGrid.findRectangleIn(area: List<Int>, photos: BooleanArray): Box {
    val scores = IntArray(photos.size) { if (photos[it]) 0 else -GAP_PENALTY }
    area.forEach { scores[it] = 1 }
    return findBestRectangle(columns, rows) { column, row -> scores[row * columns + column] }
}
