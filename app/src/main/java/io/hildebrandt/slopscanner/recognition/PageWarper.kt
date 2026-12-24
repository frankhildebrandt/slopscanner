package io.hildebrandt.slopscanner.recognition

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import io.hildebrandt.slopscanner.page.paperColor
import kotlin.math.roundToInt

private val smooth = Paint(Paint.FILTER_BITMAP_FLAG)

/**
 * Stretches the page with these [corners] to a rectangle, as if the photo had been taken from straight above.
 * What comes in from outside of the photo gets the color of the paper.
 */
fun Bitmap.warp(corners: PageCorners, heightToWidth: Double): Bitmap {
    val (top, _, bottom) = corners.edges.map { (a, b) -> a.distanceTo(b) }
    val width = maxOf(top, bottom).roundToInt()
    return createBitmap(width, (width * heightToWidth).roundToInt()).also {
        it.eraseColor(paperColor())
        it.drawPage(this, corners)
    }
}

/** Draws the part of a [photo] within these [corners] so that it covers everything. */
fun Bitmap.drawPage(photo: Bitmap, corners: PageCorners) {
    val source = corners.corners.flatMap { listOf(it.x.toFloat(), it.y.toFloat()) }.toFloatArray()
    val (right, bottom) = width.toFloat() to height.toFloat()
    val target = floatArrayOf(0f, 0f, right, 0f, right, bottom, 0f, bottom)
    Canvas(this).drawBitmap(photo, Matrix().apply { setPolyToPoly(source, 0, target, 0, corners.corners.size) }, smooth)
}
