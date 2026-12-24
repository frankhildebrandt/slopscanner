package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.blankPhoto
import io.hildebrandt.slopscanner.page.draw
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.paperColor
import io.hildebrandt.slopscanner.page.width
import kotlin.math.roundToInt

/**
 * Stretches the page with these [corners] to a rectangle, as if the photo had been taken from straight above.
 * What comes in from outside of the photo gets the color of the paper.
 */
fun Photo.warp(corners: PageCorners, heightToWidth: Double): Photo {
    val (top, _, bottom) = corners.edges.map { (a, b) -> a.distanceTo(b) }
    val width = maxOf(top, bottom).roundToInt()
    return blankPhoto(width, (width * heightToWidth).roundToInt(), paperColor()).also { it.drawPage(this, corners) }
}

/** Draws the part of a [photo] within these [corners] so that it covers everything. */
fun Photo.drawPage(photo: Photo, corners: PageCorners) {
    val (right, bottom) = width.toDouble() to height.toDouble()
    draw(photo, from = corners.corners, to = listOf(Corner(0.0, 0.0), Corner(right, 0.0), Corner(right, bottom), Corner(0.0, bottom)))
}
