package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.scaled
import io.hildebrandt.slopscanner.page.width
import kotlin.math.roundToInt
import okio.Path

/** The longest edge of a photo that both recognizers can handle. */
const val MAX_EDGE = 3072

/** The longest edge of a photo that still shows more than the page, which is cut out before it is recognized. */
const val PHOTO_EDGE = 4096

/** The longest edge of a page of a PDF, which is about 230 dpi for A4. */
const val PDF_EDGE = 2700

/** Where a photo is. The [address] is one of the platform. A photo can also be a [page] of a PDF, counted from 0. */
data class PhotoSource(val address: String, val page: Int? = null)

fun Path.toSource() = PhotoSource(toString())

/** The photo in a size that both recognizers can handle. */
fun Photo.recognizable(): Photo {
    val scale = MAX_EDGE.toDouble() / maxOf(width, height)
    return if (scale >= 1) this else scaled((width * scale).roundToInt(), (height * scale).roundToInt())
}

/** Loads a photo upright and not larger than necessary. */
interface PhotoLoader {
    /** Throws an [okio.IOException] if the photo is broken, or protected by a password or by another app. */
    suspend fun load(source: PhotoSource): Photo

    suspend fun load(file: Path): Photo = load(file.toSource())
}
