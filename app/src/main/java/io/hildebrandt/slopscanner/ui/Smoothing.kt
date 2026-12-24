package io.hildebrandt.slopscanner.ui

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.page.ShiftGrid

/** Every so many rows and columns of the grid there is a line. */
private const val LINE_STEP = 3
private val LINE_WIDTH = 1.5.dp

/**
 * Moves a bent page into place, so that the table next to it disappears, together with lines that follow its bends and
 * get straight. They fade away in the end.
 */
fun DrawScope.drawSmoothing(photo: Bitmap, grid: ShiftGrid, share: Float, color: Color) {
    val place = size.fit(photo.size)
    val corners = grid.corners { column, row -> grid.placeOf(column, row, place) - grid.shiftAt(column, row, place) * share }
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    clipRect(place.left, place.top, place.right, place.bottom) {
        drawIntoCanvas { it.nativeCanvas.drawBitmapMesh(photo, grid.columns, grid.rows, corners.toFloats(), 0, null, 0, paint) }
    }
    drawPath(grid.lines(place, share), color, alpha = 1 - share, style = Stroke(LINE_WIDTH.toPx()))
}

private fun ShiftGrid.lines(place: Rect, share: Float) = Path().apply {
    fun point(column: Int, row: Int) = placeOf(column, row, place) + shiftAt(column, row, place) * (1 - share)
    for (row in 0..rows step LINE_STEP) addLine((0..columns).map { point(it, row) })
    for (column in 0..columns step LINE_STEP) addLine((0..rows).map { point(column, it) })
}

private fun Path.addLine(points: List<Offset>) =
    points.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }

private fun ShiftGrid.corners(place: (column: Int, row: Int) -> Offset): List<Offset> =
    (0..rows).flatMap { row -> (0..columns).map { column -> place(column, row) } }

private fun ShiftGrid.placeOf(column: Int, row: Int, place: Rect) =
    Offset(place.left + place.width * column / columns, place.top + place.height * row / rows)

private fun ShiftGrid.shiftAt(column: Int, row: Int, place: Rect): Offset {
    val index = 2 * (row * (columns + 1) + column)
    return Offset(shifts[index] * place.width, shifts[index + 1] * place.height)
}
