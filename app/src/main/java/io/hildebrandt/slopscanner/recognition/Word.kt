package io.hildebrandt.slopscanner.recognition

/** A rectangle in photo pixels. */
data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

data class Emphasis(val bold: Boolean = false, val italic: Boolean = false)

/** A word as it appears in the photo. */
data class Word(val text: String, val box: Box, val emphasis: Emphasis = Emphasis())
