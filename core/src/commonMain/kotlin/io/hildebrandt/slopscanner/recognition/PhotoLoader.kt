package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import okio.Path

/** The longest edge of a photo that both recognizers can handle. */
const val MAX_EDGE = 3072

/** The longest edge of a page of a PDF, which is about 230 dpi for A4. */
const val PDF_EDGE = 2700

/** Where a photo is. The [address] is one of the platform. A photo can also be a [page] of a PDF, counted from 0. */
data class PhotoSource(val address: String, val page: Int? = null)

fun Path.toSource() = PhotoSource(toString())

/** Loads a photo upright and not larger than necessary. */
interface PhotoLoader {
    /** Throws an [okio.IOException] if the photo is broken, or protected by a password or by another app. */
    suspend fun load(source: PhotoSource): Photo

    suspend fun load(file: Path): Photo = load(file.toSource())
}
