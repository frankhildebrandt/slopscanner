package io.hildebrandt.slopscanner.page

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import kotlin.math.atan2

private val smooth = Paint(Paint.FILTER_BITMAP_FLAG)

/**
 * The parts of a photo to the left and to the right of a [fold]. They are turned so that the fold is upright.
 * What comes in from outside of the photo gets the color of the paper.
 */
fun Bitmap.cutAt(fold: Fold): List<Bitmap> {
    val (top, bottom) = fold.top * width to fold.bottom * width
    val upright = Matrix().apply { setRotate(Math.toDegrees(atan2(bottom - top, height.toFloat()).toDouble()).toFloat()) }
    val paper = paperColor()
    return listOf(
        turn(upright, paper, floatArrayOf(0f, 0f, top, 0f, bottom, height.toFloat(), 0f, height.toFloat())),
        turn(upright, paper, floatArrayOf(top, 0f, width.toFloat(), 0f, width.toFloat(), height.toFloat(), bottom, height.toFloat())),
    )
}

/** Turns the photo and keeps the smallest rectangle around the given [corners]. */
private fun Bitmap.turn(matrix: Matrix, background: Int, corners: FloatArray): Bitmap {
    val turned = corners.copyOf().also(matrix::mapPoints)
    val (x, y) = turned.indices.partition { it % 2 == 0 }.toList().map { places -> places.map { turned[it] } }
    val bounds = Rect().also { RectF(x.min(), y.min(), x.max(), y.max()).round(it) }
    return createBitmap(bounds.width(), bounds.height()).also {
        val canvas = Canvas(it)
        canvas.drawColor(background)
        canvas.translate(-bounds.left.toFloat(), -bounds.top.toFloat())
        canvas.drawBitmap(this, matrix, smooth)
    }
}
