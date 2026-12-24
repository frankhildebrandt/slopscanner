package io.hildebrandt.slopscanner.recognition

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import io.hildebrandt.slopscanner.page.CHANNELS
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.channel
import io.hildebrandt.slopscanner.page.opaqueColor
import io.hildebrandt.slopscanner.page.toPixels
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Edges are searched in a small copy, which is faster and hides fine texture. */
private const val SEARCH_EDGE = 600f

/** Cuts the page out of a photo and straightens it. Without a clear page the photo stays as it is. */
suspend fun cropToPage(photo: Bitmap): Bitmap = withContext(Dispatchers.Default) {
    val scale = SEARCH_EDGE / maxOf(photo.width, photo.height)
    val copy = photo.scale((photo.width * scale).roundToInt(), (photo.height * scale).roundToInt()).toPixels()
    val page = findPage(copy) ?: return@withContext photo
    val (top, _, bottom) = page.outline.edges.map { (a, b) -> a.distanceTo(b) / scale }
    val width = maxOf(top, bottom).roundToInt()
    val height = (width * page.outline.heightToWidth(copy.width, copy.height)).roundToInt()
    createBitmap(width, height).also {
        val canvas = Canvas(it)
        canvas.drawBitmap(photo, page.outline.toFill(it, 1 / scale), smooth)
        if (page.isTable != null) canvas.drawBitmap(copy.coverOf(page.isTable), page.outline.toFill(it, 1f), smooth)
    }
}

private val smooth = Paint(Paint.FILTER_BITMAP_FLAG)

/** Moves the corners, which are given in a photo that is smaller by [scale], to those of the [target]. */
private fun PageCorners.toFill(target: Bitmap, scale: Float): Matrix {
    val (width, height) = target.width.toFloat() to target.height.toFloat()
    val source = corners.flatMap { listOf(it.x.toFloat() * scale, it.y.toFloat() * scale) }.toFloatArray()
    return Matrix().apply { setPolyToPoly(source, 0, floatArrayOf(0f, 0f, width, 0f, width, height, 0f, height), 0, corners.size) }
}

/** Has the usual color of the paper wherever the photo shows the table, and is transparent elsewhere. */
private fun Pixels.coverOf(isTable: BooleanArray): Bitmap {
    val paper = colors.filterIndexed { index, _ -> !isTable[index] }
    val (red, green, blue) = CHANNELS.map { channel -> paper.map { it.channel(channel) }.sorted()[paper.size / 2] }
    val cover = IntArray(colors.size) { if (isTable[it]) opaqueColor(red, green, blue) else Color.TRANSPARENT }
    return Bitmap.createBitmap(cover, width, height, Bitmap.Config.ARGB_8888)
}
