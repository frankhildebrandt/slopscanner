package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.colorsIn
import io.hildebrandt.slopscanner.page.height
import io.hildebrandt.slopscanner.page.toPhoto
import io.hildebrandt.slopscanner.page.width

/** A code can only be scanned if there is some empty paper around it. This is a share of its width. */
private const val EDGE = 0.15

/** What a QR code in a photo says and where it is. */
class PlacedCode(val content: String, val box: Box)

/** Finds the QR codes in a photo. */
interface CodeLocator {
    /** Null if the search failed, which says nothing about whether there are any. */
    suspend fun locate(photo: Photo): List<PlacedCode>?
}

/** Cuts a [code] out so that it can be scanned again. */
fun Photo.cutOut(code: PlacedCode): Photo {
    val box = code.box.padded((code.box.width * EDGE).toInt()).within(Box(0, 0, width, height))
    return Pixels(box.width, box.height, colorsIn(box)).toPhoto()
}
