package io.hildebrandt.slopscanner.rebuild

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.createBitmap
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.page.Sheet
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

/** Draws rebuilt pages on the canvas of a bitmap or of a PDF. */
class CanvasPrinter(private val fonts: AssetFonts) : PagePrinter {
    override fun toPhoto(page: RebuiltPage, scale: Float): Photo =
        createBitmap((page.width * scale).roundToInt(), (page.height * scale).roundToInt()).also {
            it.eraseColor(Color.WHITE)
            Canvas(it).apply { scale(scale, scale) }.drawPage(page)
        }

    override fun toPdf(pages: List<RebuiltPage>, format: PageFormat?): ByteArray {
        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, page -> document.add(page, index + 1, Sheet.of(format, page.width, page.height)) }
            return ByteArrayOutputStream().also(document::writeTo).toByteArray()
        } finally {
            document.close()
        }
    }

    private fun PdfDocument.add(page: RebuiltPage, number: Int, sheet: Sheet) {
        val target = startPage(PdfDocument.PageInfo.Builder(sheet.width.roundToInt(), sheet.height.roundToInt(), number).create())
        target.canvas.translate(sheet.left.toFloat(), sheet.top.toFloat())
        target.canvas.scale((sheet.photoWidth / page.width).toFloat(), (sheet.photoHeight / page.height).toFloat())
        target.canvas.drawPage(page)
        finishPage(target)
    }

    private fun Canvas.drawPage(page: RebuiltPage) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        page.pictures.forEach { drawBitmap(it.image, it.left.toFloat(), it.top.toFloat(), paint) }
        page.rules.forEach { drawRule(it, paint) }
        page.texts.forEach { drawText(it, paint) }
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
