package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.recognition.Emphasis

/** Open fonts that are as wide as a common one, so that every line keeps its length. */
enum class FontFamily(val file: String) {
    ARIAL("LiberationSans"),
    TIMES("LiberationSerif"),
    COURIER("LiberationMono"),
    CALIBRI("Carlito"),
    GEORGIA("Gelasio"),
}

data class Font(val family: FontFamily, val emphasis: Emphasis = Emphasis()) {
    /** The name of the file that comes with the app. */
    val file: String
        get() = "${family.file}-" + when {
            emphasis.bold && emphasis.italic -> "BoldItalic"
            emphasis.bold -> "Bold"
            emphasis.italic -> "Italic"
            else -> "Regular"
        } + ".ttf"
}

/** Where the ink of a text is at a font size of 1, seen from the start of its baseline. */
class InkBounds(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/** Where a text begins on an empty canvas of so many [columns] and [rows] of pixels, and its font [size]. */
class Placement(val x: Float, val baseline: Float, val size: Float, val columns: Int, val rows: Int)

/**
 * Sets text in the fonts of the app. Letters that are printed as one, like ff, are kept apart, because they cannot be
 * found or copied in a PDF.
 */
interface Fonts {
    fun boundsOf(text: String, font: Font): InkBounds

    /** How much ink is in each pixel of the canvas once the [text] has been printed on it, from 0 to 1. */
    fun print(text: String, font: Font, placement: Placement): FloatArray
}
