package io.hildebrandt.slopscanner.page

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

private const val JPEG_QUALITY = 92

fun Bitmap.toPixels(): Pixels =
    Pixels(width, height, IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) })

fun Pixels.toBitmap(): Bitmap = Bitmap.createBitmap(colors, width, height, Bitmap.Config.ARGB_8888)

fun Bitmap.saveTo(file: File) {
    file.outputStream().use { compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
}

/** Creates an edited copy of a photo. */
fun renderLook(photo: File, look: PageLook, target: File) {
    val page = BitmapFactory.decodeFile(photo.path).toPixels()
    page.applyLook(look, PaperLight.measure(page))
    page.toBitmap().saveTo(target)
}
