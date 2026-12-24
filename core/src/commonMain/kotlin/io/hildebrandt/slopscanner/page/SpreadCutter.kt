package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The parts of a photo to the left and to the right of a [fold]. They are turned so that the fold is upright.
 * What comes in from outside of the photo gets the color of the paper.
 */
fun Photo.cutAt(fold: Fold): List<Photo> {
    val (right, bottom) = width.toDouble() to height.toDouble()
    val (foldTop, foldBottom) = Corner(fold.top * right, 0.0) to Corner(fold.bottom * right, bottom)
    val angle = atan2(foldBottom.x - foldTop.x, bottom)
    val paper = paperColor()
    return listOf(
        turn(angle, paper, listOf(Corner(0.0, 0.0), foldTop, foldBottom, Corner(0.0, bottom))),
        turn(angle, paper, listOf(foldTop, Corner(right, 0.0), Corner(right, bottom), foldBottom)),
    )
}

/** Turns the photo to the right by an [angle] in radians and keeps the smallest rectangle around the given [corners]. */
private fun Photo.turn(angle: Double, background: Int, corners: List<Corner>): Photo {
    val turned = corners.map { it.turned(angle) }
    val left = turned.minOf { it.x }.roundToInt()
    val top = turned.minOf { it.y }.roundToInt()
    val part = blankPhoto(turned.maxOf { it.x }.roundToInt() - left, turned.maxOf { it.y }.roundToInt() - top, background)
    val whole = listOf(Corner(0.0, 0.0), Corner(width.toDouble(), 0.0), Corner(width.toDouble(), height.toDouble()), Corner(0.0, height.toDouble()))
    part.draw(this, from = whole, to = whole.map { it.turned(angle) - Corner(left.toDouble(), top.toDouble()) })
    return part
}

private fun Corner.turned(angle: Double) = Corner(x * cos(angle) - y * sin(angle), x * sin(angle) + y * cos(angle))
