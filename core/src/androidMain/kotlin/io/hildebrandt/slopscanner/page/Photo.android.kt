package io.hildebrandt.slopscanner.page

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.roundToInt
import okio.IOException
import okio.Path

private const val BEST_QUALITY = 100
private const val QUARTER = 90f
private val smooth = Paint(Paint.FILTER_BITMAP_FLAG)

actual typealias Photo = Bitmap

actual val Photo.width: Int get() = getWidth()
actual val Photo.height: Int get() = getHeight()

actual fun Photo.toPixels(): Pixels = Pixels(getWidth(), getHeight(), colorsIn(Box(0, 0, getWidth(), getHeight())))

actual fun Pixels.toPhoto(): Photo = Bitmap.createBitmap(colors, width, height, Bitmap.Config.ARGB_8888)

actual fun Photo.colorsIn(box: Box): IntArray =
    IntArray(box.width * box.height).also { getPixels(it, 0, box.width, box.left, box.top, box.width, box.height) }

actual fun Photo.scaled(width: Int, height: Int): Photo = scale(width, height)

actual fun Photo.turned(quarters: Int): Photo =
    if (quarters == 0) this
    else Bitmap.createBitmap(this, 0, 0, getWidth(), getHeight(), Matrix().apply { postRotate(QUARTER * quarters) }, true)

actual fun blankPhoto(width: Int, height: Int, color: Int): Photo = createBitmap(width, height).apply { eraseColor(color) }

actual fun Photo.draw(photo: Photo, from: List<Corner>, to: List<Corner>) {
    val matrix = Matrix().apply { setPolyToPoly(from.toFloats(), 0, to.toFloats(), 0, from.size) }
    Canvas(this).drawBitmap(photo, matrix, smooth)
}

actual fun Photo.saveTo(file: Path, isCompressed: Boolean) = file.toFile().outputStream().use {
    val format = if (isCompressed) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
    if (!compress(format, (JPEG_QUALITY * BEST_QUALITY).roundToInt(), it)) throw IOException("Cannot write $file")
    it.fd.sync()
}

actual fun openPhoto(file: Path): Photo = BitmapFactory.decodeFile(file.toString())

private fun List<Corner>.toFloats(): FloatArray = flatMap { listOf(it.x.toFloat(), it.y.toFloat()) }.toFloatArray()
