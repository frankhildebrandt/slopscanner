package io.hildebrandt.slopscanner.recognition

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import io.hildebrandt.slopscanner.page.toPixels
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Edges are searched in a small copy, which is faster and hides fine texture. */
private const val SEARCH_EDGE = 600f

/** Cuts the page out of a photo and straightens it. Without a clear page the photo stays as it is. */
suspend fun cropToPage(photo: Bitmap): Bitmap = withContext(Dispatchers.Default) {
    val scale = SEARCH_EDGE / maxOf(photo.width, photo.height)
    val copy = photo.scale((photo.width * scale).roundToInt(), (photo.height * scale).roundToInt())
    val page = findPage(copy.toPixels())
    if (page == null) photo else photo.cutOut(page, 1 / scale, page.heightToWidth(copy.width, copy.height))
}

private fun Bitmap.cutOut(page: PageCorners, scale: Float, heightToWidth: Double): Bitmap {
    val (top, _, bottom) = page.edges.map { (a, b) -> a.distanceTo(b) * scale }
    val width = maxOf(top, bottom).roundToInt()
    val height = (width * heightToWidth).roundToInt()
    val source = page.corners.flatMap { listOf(it.x.toFloat() * scale, it.y.toFloat() * scale) }.toFloatArray()
    val target = floatArrayOf(0f, 0f, width.toFloat(), 0f, width.toFloat(), height.toFloat(), 0f, height.toFloat())
    val matrix = Matrix().apply { setPolyToPoly(source, 0, target, 0, page.corners.size) }
    return createBitmap(width, height).also {
        Canvas(it).drawBitmap(this, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
