package io.hildebrandt.slopscanner.rebuild

import android.content.res.AssetManager
import android.graphics.Typeface
import io.hildebrandt.slopscanner.recognition.Emphasis

/** Open fonts that are as wide as a common one, so that every line keeps its length. */
enum class FontFamily(val file: String) {
    ARIAL("LiberationSans"),
    TIMES("LiberationSerif"),
    COURIER("LiberationMono"),
    CALIBRI("Carlito"),
    GEORGIA("Gelasio"),
}

/** Letters that are printed as one, like ff, cannot be found or copied in a PDF. */
const val NO_LIGATURES = "'liga' 0, 'clig' 0"

data class Font(val family: FontFamily, val emphasis: Emphasis = Emphasis())

/** Loads the fonts that come with the app. */
class Fonts(private val assets: AssetManager) {
    private val typefaces = mutableMapOf<Font, Typeface>()

    @Synchronized
    operator fun get(font: Font): Typeface = typefaces.getOrPut(font) {
        Typeface.createFromAsset(assets, "fonts/${font.family.file}-${font.emphasis.style}.ttf")
    }

    private val Emphasis.style: String
        get() = when {
            bold && italic -> "BoldItalic"
            bold -> "Bold"
            italic -> "Italic"
            else -> "Regular"
        }
}
