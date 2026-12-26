package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.colorsIn
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.toGrayImage
import io.hildebrandt.slopscanner.page.toPhoto
import io.hildebrandt.slopscanner.page.width

/** The edge of the parts of a photo that are searched one by one. A tiny code fits into the part that two of them share. */
private const val PART_EDGE = 600
private const val SHARED_EDGE = 150

/** The dots of a tiny code are only two pixels wide, which is too small for the recognizers. */
private const val ZOOM = 4

/**
 * Finds the QR codes in a photo, even the tiny ones that only show up in an enlarged and sharpened part of it. Null if
 * the search failed.
 */
internal suspend fun CodeLocator.locateAll(photo: Photo): List<PlacedCode>? {
    val large = locate(photo) ?: return null
    val tiny = photo.parts().flatMap { locateIn(photo, it) ?: return null }
    return (large + tiny).distinctBy { it.content }
}

private suspend fun CodeLocator.locateIn(photo: Photo, part: Box): List<PlacedCode>? {
    val excerpt = Pixels(part.width, part.height, photo.colorsIn(part)).toGrayImage()
    return locate(excerpt.enlarged(ZOOM).sharpened().toPixels().toPhoto())?.map { PlacedCode(it.content, it.box.placedIn(part)) }
}

private fun Box.placedIn(part: Box) =
    Box(part.left + left / ZOOM, part.top + top / ZOOM, part.left + right / ZOOM, part.top + bottom / ZOOM)

private fun Photo.parts(): List<Box> = partStarts(height).flatMap { top ->
    partStarts(width).map { left -> Box(left, top, left + PART_EDGE, top + PART_EDGE).within(Box(0, 0, width, height)) }
}

private fun partStarts(length: Int): IntProgression = 0 until length - SHARED_EDGE step PART_EDGE - SHARED_EDGE
