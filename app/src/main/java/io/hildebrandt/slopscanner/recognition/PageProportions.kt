package io.hildebrandt.slopscanner.recognition

import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sqrt

/** The usual main camera of a phone: focal length and image diagonal in millimeters on 35 mm film. */
private const val FOCAL_LENGTH = 26.0
private const val DIAGONAL = 43.267

/**
 * The height of a page divided by its width. The edges in a tilted photo are shortened differently, so
 * this follows from how the edges run together (Zhang and He, "Whiteboard scanning", 2007). The camera was
 * pointed at the middle of the photo, which has another place if only a part of it is left.
 */
fun PageCorners.heightToWidth(
    photoWidth: Int, photoHeight: Int, middle: Corner = Corner(photoWidth / 2.0, photoHeight / 2.0),
): Double {
    val (topLeft, topRight, bottomRight, bottomLeft) =
        corners.map { doubleArrayOf(it.x - middle.x, it.y - middle.y, 1.0) }
    val focalLength = FOCAL_LENGTH / DIAGONAL * hypot(photoWidth.toDouble(), photoHeight.toDouble())
    val diagonal = topLeft cross bottomRight
    val rightDepth = (diagonal dot bottomLeft) / ((topRight cross bottomRight) dot bottomLeft)
    val bottomDepth = (diagonal dot topRight) / ((bottomLeft cross bottomRight) dot topRight)
    fun edgeLength(corner: DoubleArray, depth: Double): Double {
        val (x, y, z) = corner.indices.map { depth * corner[it] - topLeft[it] }
        return sqrt((x.pow(2) + y.pow(2)) / focalLength.pow(2) + z.pow(2))
    }
    return edgeLength(bottomLeft, bottomDepth) / edgeLength(topRight, rightDepth)
}

private infix fun DoubleArray.dot(other: DoubleArray): Double = indices.sumOf { this[it] * other[it] }

private infix fun DoubleArray.cross(other: DoubleArray): DoubleArray = doubleArrayOf(
    this[1] * other[2] - this[2] * other[1],
    this[2] * other[0] - this[0] * other[2],
    this[0] * other[1] - this[1] * other[0],
)
