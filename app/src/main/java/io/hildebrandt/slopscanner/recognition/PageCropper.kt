package io.hildebrandt.slopscanner.recognition

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Edges are searched in a small copy, which is faster and hides fine texture. */
private const val SEARCH_EDGE = 600f

/** Cuts the page out of a photo and straightens it. Without a clear page the photo stays as it is. */
suspend fun cropToPage(photo: Bitmap): Bitmap = withContext(Dispatchers.Default) {
    val scale = SEARCH_EDGE / maxOf(photo.width, photo.height)
    val copy = photo.scale((photo.width * scale).roundToInt(), (photo.height * scale).roundToInt())
    findPage(copy.toWhiteness())?.let { photo.straighten(it, 1 / scale) } ?: photo
}

/** The darkest color channel, because a wooden table may be bright but is never as white as paper. */
private fun Bitmap.toWhiteness(): Whiteness {
    val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    return Whiteness(width, height, IntArray(pixels.size) { index ->
        minOf(Color.red(pixels[index]), Color.green(pixels[index]), Color.blue(pixels[index]))
    })
}

private fun Bitmap.straighten(page: PageCorners, scale: Float): Bitmap {
    val (top, right, bottom, left) = page.edges.map { (a, b) -> a.distanceTo(b) * scale }
    val width = maxOf(top, bottom).roundToInt()
    val height = maxOf(left, right).roundToInt()
    val source = page.corners.flatMap { listOf(it.x.toFloat() * scale, it.y.toFloat() * scale) }.toFloatArray()
    val target = floatArrayOf(0f, 0f, width.toFloat(), 0f, width.toFloat(), height.toFloat(), 0f, height.toFloat())
    val matrix = Matrix().apply { setPolyToPoly(source, 0, target, 0, page.corners.size) }
    return createBitmap(width, height).also {
        Canvas(it).drawBitmap(this, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
