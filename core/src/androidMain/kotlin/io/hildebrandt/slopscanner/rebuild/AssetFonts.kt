package io.hildebrandt.slopscanner.rebuild

import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import io.hildebrandt.slopscanner.page.toPixels

internal const val NO_LIGATURES = "'liga' 0, 'clig' 0"

/** Large enough to measure a word exactly, although its bounds are whole numbers. */
private const val MEASURED_SIZE = 1000f

/** Loads the fonts from the assets of the app. */
class AssetFonts(private val assets: AssetManager) : Fonts {
    private val typefaces = mutableMapOf<Font, Typeface>()

    @Synchronized
    operator fun get(font: Font): Typeface =
        typefaces.getOrPut(font) { Typeface.createFromAsset(assets, "fonts/${font.file}") }

    override fun boundsOf(text: String, font: Font): InkBounds {
        val bounds = Rect().also { paintOf(font, MEASURED_SIZE).getTextBounds(text, 0, text.length, it) }
        return InkBounds(
            bounds.left / MEASURED_SIZE, bounds.top / MEASURED_SIZE, bounds.right / MEASURED_SIZE, bounds.bottom / MEASURED_SIZE,
        )
    }

    override fun print(text: String, font: Font, placement: Placement): FloatArray {
        val image = createBitmap(placement.columns, placement.rows)
        Canvas(image).drawText(text, placement.x, placement.baseline, paintOf(font, placement.size))
        val colors = image.toPixels().colors
        return FloatArray(colors.size) { (colors[it] ushr 24) / 255f }
    }

    private fun paintOf(font: Font, size: Float) =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.LINEAR_TEXT_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            hinting = Paint.HINTING_OFF
            typeface = this@AssetFonts[font]
            fontFeatureSettings = NO_LIGATURES
            textSize = size
        }
}
