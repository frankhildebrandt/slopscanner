package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Corner
import okio.Path

const val TRANSPARENT = 0

/** A photo in the memory, in the form that the platform can show, scale and store fast. */
expect class Photo

expect val Photo.width: Int
expect val Photo.height: Int

/** A copy that can be examined and changed. */
expect fun Photo.toPixels(): Pixels

expect fun Pixels.toPhoto(): Photo

/** The colors of a part that has to be inside of the photo, row by row. */
expect fun Photo.colorsIn(box: Box): IntArray

expect fun Photo.scaled(width: Int, height: Int): Photo

/** Turns the photo to the right by 90 degrees so many [quarters]. */
expect fun Photo.turned(quarters: Int): Photo

/** A photo in a single color that can be drawn on. */
expect fun blankPhoto(width: Int, height: Int, color: Int): Photo

/** Draws the [photo] so that the four points [from] come to lie on the points [to]. */
expect fun Photo.draw(photo: Photo, from: List<Corner>, to: List<Corner>)

/**
 * Writes a JPEG or, if nothing [isCompressed], a PNG that keeps every pixel. Waits until it is on the disk, so that it is
 * not lost if the device goes off right after.
 */
expect fun Photo.saveTo(file: Path, isCompressed: Boolean = true)

/** Opens a photo that the app has saved, in its full size. */
expect fun openPhoto(file: Path): Photo

/** Creates an edited copy of a photo, which is compressed if the photo is. */
fun renderLook(photo: Path, look: PageLook, target: Path) {
    val page = openPhoto(photo).toPixels()
    page.applyLook(look, PaperLight.measureWhite(page))
    page.toPhoto().saveTo(target, isCompressed = !photo.isLossless())
}
