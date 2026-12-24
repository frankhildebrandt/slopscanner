package io.hildebrandt.slopscanner.recognition

import android.graphics.Bitmap
import android.graphics.Matrix
import kotlin.math.roundToInt

private const val QUARTER = 90
private const val QUARTERS = 4

/** A photo and where its text is. It has been turned to the right by 90 degrees so many [quarters]. */
class ReadPhoto(val photo: Bitmap, val reading: PageReading, val quarters: Int = 0)

/**
 * Reads a photo and turns it if its print lies on its side or upside down. The recognizer reads turned print
 * just as well, but the direction it reports for handwriting is no more than a guess.
 */
suspend fun PhotoReader.locateUpright(photo: Bitmap): ReadPhoto {
    val reading = locate(photo)
    val quarters = quarterTurns(-reading.angle)
    if (quarters == 0 || reading.isHandwritten) return ReadPhoto(photo, reading)
    val turned = photo.turned(quarters)
    return ReadPhoto(turned, locate(turned), quarters)
}

/** How many times 90 degrees to the right come closest to the [angle], from 0 to 3. */
internal fun quarterTurns(angle: Float): Int = (angle / QUARTER).roundToInt().mod(QUARTERS)

/** Turns the photo to the right by 90 degrees so many [quarters]. */
fun Bitmap.turned(quarters: Int): Bitmap =
    if (quarters == 0) this
    else Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(QUARTER * quarters.toFloat()) }, true)
