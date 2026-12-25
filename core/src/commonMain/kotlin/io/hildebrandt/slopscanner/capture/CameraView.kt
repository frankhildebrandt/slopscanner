package io.hildebrandt.slopscanner.capture

import io.hildebrandt.slopscanner.page.Pixels
import kotlin.math.log2

/** The longest edge of a picture that is small enough to look at several of them per second. */
const val PICTURE_EDGE = 500

/** The time between two pictures. More of them would only warm up the device. */
const val PICTURE_MILLIS = 100L

private const val BASE_ISO = 100

/**
 * What the camera sees at a moment, given in [millis] of any clock. The [picture] is not larger than [PICTURE_EDGE].
 * The [light] is null if the camera does not tell it. [isAtNearLimit] is true if it cannot focus on anything closer.
 */
class CameraView(val picture: Pixels, val millis: Long, val light: Double?, val isFocused: Boolean, val isAtNearLimit: Boolean)

/**
 * How bright the scene is, whatever the picture looks like, because the camera makes up for the dark. This is the exposure
 * value for ISO 100: 5 for a dim living room, 8 for an office, 15 for the sun. One more is twice the light.
 */
fun lightValue(aperture: Double, seconds: Double, iso: Double): Double = log2(aperture * aperture / seconds * BASE_ISO / iso)
