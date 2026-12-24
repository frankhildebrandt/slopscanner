package io.hildebrandt.slopscanner.export

import android.graphics.pdf.PdfDocument
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.Sheet
import io.hildebrandt.slopscanner.rebuild.RebuiltPage
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

/** Writes rebuilt pages as a PDF with real text. */
fun writeRebuiltPdf(pages: List<RebuiltPage>, format: PageFormat?): ByteArray {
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
    page.drawOn(target.canvas)
    finishPage(target)
}
