package io.hildebrandt.slopscanner.capture

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Less than this of the way up lies in the screen if the camera looks down at a table rather than at a wall. */
private const val MIN_UPRIGHT = 0.75

private const val QUARTERS = 4

/**
 * How many times a photo has to be turned to the right by 90 degrees so that the top of a wall is at its top. Handwriting on
 * a board does not tell. The way up is given as seen from the screen, in any unit: to its [right] side, to its [top] and [out]
 * of it. Over a table it says nothing about the page, so the photo stays as it is.
 */
fun quartersToUpright(right: Double, top: Double, out: Double): Int {
    val length = sqrt(right * right + top * top + out * out)
    return if (hypot(right, top) <= MIN_UPRIGHT * length) 0 else (-atan2(right, top) / (PI / 2)).roundToInt().mod(QUARTERS)
}
