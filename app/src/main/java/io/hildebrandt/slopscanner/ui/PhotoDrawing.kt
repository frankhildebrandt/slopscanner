package io.hildebrandt.slopscanner.ui

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas

val Bitmap.size: Size get() = Size(width.toFloat(), height.toFloat())

val Rect.corners: List<Offset> get() = listOf(topLeft, topRight, bottomRight, bottomLeft)

/** The largest place for something of the shape of [content], in the middle. */
fun Size.fit(content: Size): Rect {
    val scale = minOf(width / content.width, height / content.height)
    val size = content * scale
    return Rect(Offset((width - size.width) / 2, (height - size.height) / 2), size)
}

fun List<Offset>.toFloats(): FloatArray = flatMap { listOf(it.x, it.y) }.toFloatArray()

fun Path.addPolygon(points: List<Offset>) {
    points.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
    close()
}

/** Draws the [photo] so that the points [from] come to lie on [to]. */
fun DrawScope.drawPhoto(photo: Bitmap, from: List<Offset>, to: List<Offset>, alpha: Float = 1f) {
    val matrix = Matrix().apply { setPolyToPoly(from.toFloats(), 0, to.toFloats(), 0, from.size) }
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { this.alpha = (alpha * 255).toInt() }
    drawIntoCanvas { it.nativeCanvas.drawBitmap(photo, matrix, paint) }
}

/** Draws the [photo] as large as possible in the middle. */
fun DrawScope.drawPhoto(photo: Bitmap) = drawPhoto(photo, Rect(Offset.Zero, photo.size).corners, size.fit(photo.size).corners)
