package io.hildebrandt.slopscanner.page

const val RED = 16
const val GREEN = 8
const val BLUE = 0

/** The color channels, named by the position of their bits. */
val CHANNELS = intArrayOf(RED, GREEN, BLUE)

/** An image as plain ARGB numbers, row by row, so it can be examined and changed without Android. */
class Pixels(val width: Int, val height: Int, val colors: IntArray)

/** The value of one color channel from 0 to 255. */
fun Int.channel(channel: Int): Int = this shr channel and 0xFF

fun opaqueColor(red: Int, green: Int, blue: Int): Int = 0xFF shl 24 or (red shl RED) or (green shl GREEN) or blue

/** How bright a color appears to the eye. */
fun brightness(red: Float, green: Float, blue: Float): Float = 0.3f * red + 0.59f * green + 0.11f * blue

fun Int.brightness(): Float = brightness(channel(RED).toFloat(), channel(GREEN).toFloat(), channel(BLUE).toFloat())
