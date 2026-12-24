package io.hildebrandt.slopscanner.rebuild

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.createBitmap

/** A picture and the place of its top left corner. */
class Picture(val image: Bitmap, val left: Int, val top: Int)

/** A word that begins at [x] on the [baseline]. The [stretch] makes it as wide as in the photo. */
class RebuiltText(
    val text: String,
    val x: Float,
    val baseline: Float,
    val size: Float,
    val stretch: Float,
    val font: Font,
    val color: Int,
)

/** A page that has been set again with real letters. All places are pixels of the photo with this [width] and [height]. */
class RebuiltPage(
    val width: Int,
    val height: Int,
    private val pictures: List<Picture>,
    private val rules: List<Rule>,
    private val texts: List<RebuiltText>,
    private val fonts: Fonts,
) {
    fun toBitmap(): Bitmap = createBitmap(width, height).also {
        it.eraseColor(Color.WHITE)
        drawOn(Canvas(it))
    }

    fun drawOn(canvas: Canvas) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        pictures.forEach { canvas.drawBitmap(it.image, it.left.toFloat(), it.top.toFloat(), paint) }
        rules.forEach { canvas.drawRule(it, paint) }
        texts.forEach { canvas.drawText(it, paint) }
    }

    private fun Canvas.drawRule(rule: Rule, paint: Paint) {
        val (start, end) = rule.start.toFloat() to rule.end + 1f
        val first = (rule.across - rule.thickness / 2).toFloat()
        val last = (rule.across + rule.thickness / 2).toFloat()
        paint.color = rule.color
        if (rule.isUpright) drawRect(first, start, last, end, paint) else drawRect(start, first, end, last, paint)
    }

    /** The space at the end keeps words apart when they are copied from a PDF. */
    private fun Canvas.drawText(text: RebuiltText, paint: Paint) {
        paint.typeface = fonts[text.font]
        paint.fontFeatureSettings = NO_LIGATURES
        paint.textSize = text.size
        paint.textScaleX = text.stretch
        paint.color = text.color
        drawText("${text.text} ", text.x, text.baseline, paint)
    }
}
