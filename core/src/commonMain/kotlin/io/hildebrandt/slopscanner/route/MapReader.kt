package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.colorsIn
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.scaled
import io.hildebrandt.slopscanner.page.toPhoto
import io.hildebrandt.slopscanner.page.width
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.recognition.MAX_EDGE
import io.hildebrandt.slopscanner.recognition.TextLocator
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt

/** How much of the map around the line is read, as a share of the size of the line and at least of the photo. */
private const val MARGIN = 0.5
private const val MIN_MARGIN = 0.2

/** Names on maps are small, so they are enlarged for the text recognition, but not more than this. */
private const val MAX_ZOOM = 3.0

/** Reads the names around the [line], whose photo is so many times larger than the map it was traced on. */
internal suspend fun TextLocator.readLabels(photo: Photo, line: List<Corner>, photoScale: Double): List<MapLabel> {
    val part = photo.partAround(line.map { it * photoScale })
    val zoom = minOf(MAX_EDGE.toDouble() / maxOf(part.width, part.height), MAX_ZOOM)
    val excerpt = Pixels(part.width, part.height, photo.colorsIn(part)).toPhoto()
    val reading = try {
        fun scaledSide(side: Int) = (side * zoom).roundToInt().coerceAtLeast(1)
        locate(excerpt.scaled(scaledSide(part.width), scaledSide(part.height)))
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // A failure of the local recognizer, even an IOException, says nothing about the network.
        throw RouteException(RouteFailure.READ_FAILED)
    }
    return findLabels(reading, line) { box ->
        fun place(value: Int, start: Int) = ((value / zoom + start) / photoScale).roundToInt()
        Box(place(box.left, part.left), place(box.top, part.top), place(box.right, part.left), place(box.bottom, part.top))
    }
}

private fun Photo.partAround(line: List<Corner>): Box {
    val (left, right) = line.minOf { it.x } to line.maxOf { it.x }
    val (top, bottom) = line.minOf { it.y } to line.maxOf { it.y }
    val margin = maxOf(MARGIN * maxOf(right - left, bottom - top), MIN_MARGIN * maxOf(width, height))
    return Box(
        (left - margin).toInt().coerceAtLeast(0), (top - margin).toInt().coerceAtLeast(0),
        (right + margin).toInt().coerceAtMost(width), (bottom + margin).toInt().coerceAtMost(height),
    )
}
