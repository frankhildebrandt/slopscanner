package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Where the pixels of a photo lie on the flat map: it is turned and enlarged by the complex number [real] + i [imaginary]
 * and then moved by the [shift]. In a photo y grows downwards, on the map it grows to the north.
 */
internal class Similarity(val real: Double, val imaginary: Double, val shift: Corner) {
    /** Meters on the flat map per pixel. */
    val scale: Double get() = hypot(real, imaginary)

    /** How far north is turned away from the top of the photo, in degrees. */
    val angle: Double get() = atan2(imaginary, real) * 180 / PI

    fun toMap(pixel: Corner) = turned(pixel) + shift

    fun toPhoto(place: Corner): Corner {
        val x = place.x - shift.x
        val y = place.y - shift.y
        val square = real * real + imaginary * imaginary
        return Corner((x * real + y * imaginary) / square, (x * imaginary - y * real) / square)
    }

    /** Turned and enlarged around the [pixel], which then lies at another [place]. */
    fun changed(pixel: Corner, place: Corner, turn: Corner): Similarity {
        val changed = Similarity(real * turn.x - imaginary * turn.y, real * turn.y + imaginary * turn.x, Corner(0.0, 0.0))
        return Similarity(changed.real, changed.imaginary, place - changed.turned(pixel))
    }

    private fun turned(pixel: Corner) =
        Corner(real * pixel.x + imaginary * pixel.y, imaginary * pixel.x - real * pixel.y)
}

/** A pixel and the place on the flat map that it should show. A larger [weight] counts more. */
internal class Anchor(val pixel: Corner, val place: Corner, val weight: Double = 1.0)

/** Fits all anchors with the least squares. They must not all be the same. */
internal fun fitSimilarity(anchors: List<Anchor>): Similarity {
    val pixel = anchors.weightedMean { it.pixel }
    val place = anchors.weightedMean { it.place }
    var real = 0.0
    var imaginary = 0.0
    var square = 0.0
    for (anchor in anchors) {
        val from = anchor.pixel - pixel
        val to = anchor.place - place
        real += anchor.weight * (to.x * from.x - to.y * from.y)
        imaginary += anchor.weight * (to.y * from.x + to.x * from.y)
        square += anchor.weight * (from.x * from.x + from.y * from.y)
    }
    return Similarity(real / square, imaginary / square, Corner(0.0, 0.0)).changed(pixel, place, Corner(1.0, 0.0))
}

private fun List<Anchor>.weightedMean(point: (Anchor) -> Corner): Corner =
    fold(Corner(0.0, 0.0)) { sum, anchor -> sum + point(anchor) * anchor.weight } * (1 / sumOf { it.weight })
