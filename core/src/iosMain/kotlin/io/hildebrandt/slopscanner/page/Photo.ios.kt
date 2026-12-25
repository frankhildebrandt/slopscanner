package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Corner
import okio.Path

private const val QUARTERS = 4

/** The platform has no image type that can be examined and warped fast, so a photo is just its pixels. */
actual class Photo(internal val pixels: Pixels)

actual val Photo.width: Int get() = pixels.width
actual val Photo.height: Int get() = pixels.height

actual fun Photo.toPixels(): Pixels = Pixels(width, height, pixels.colors.copyOf())

actual fun Pixels.toPhoto(): Photo = Photo(this)

actual fun Photo.colorsIn(box: Box): IntArray =
    IntArray(box.width * box.height) { pixels.colors[(box.top + it / box.width) * width + box.left + it % box.width] }

actual fun Photo.scaled(width: Int, height: Int): Photo =
    blankPhoto(width, height, TRANSPARENT).also { it.draw(this, from = corners(), to = it.corners()) }

actual fun Photo.turned(quarters: Int): Photo = when (quarters % QUARTERS) {
    0 -> this
    1 -> rearranged(height, width) { x, y -> (height - 1 - x) * width + y }
    2 -> rearranged(width, height) { x, y -> (height - 1 - y) * width + width - 1 - x }
    else -> rearranged(height, width) { x, y -> x * width + width - 1 - y }
}

actual fun blankPhoto(width: Int, height: Int, color: Int): Photo =
    Photo(Pixels(width, height, IntArray(width * height).apply { fill(color) }))

actual fun Photo.draw(photo: Photo, from: List<Corner>, to: List<Corner>) = pixels.draw(photo.pixels, from, to)

actual fun Photo.saveTo(file: Path, isCompressed: Boolean) = pixels.useImage { it.saveTo(file, if (isCompressed) JPEG_TYPE else PNG_TYPE) }

actual fun openPhoto(file: Path): Photo = openImage(file.toString()).toPhoto()

private fun Photo.corners(): List<Corner> {
    val (right, bottom) = width.toDouble() to height.toDouble()
    return listOf(Corner(0.0, 0.0), Corner(right, 0.0), Corner(right, bottom), Corner(0.0, bottom))
}

/** Takes the color of every pixel from the index in this photo that [source] tells. */
private inline fun Photo.rearranged(width: Int, height: Int, crossinline source: (x: Int, y: Int) -> Int): Photo {
    val colors = IntArray(width * height)
    parallelRows(height) { rows ->
        for (y in rows) for (x in 0 until width) colors[y * width + x] = pixels.colors[source(x, y)]
    }
    return Photo(Pixels(width, height, colors))
}
