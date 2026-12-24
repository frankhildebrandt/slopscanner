package io.hildebrandt.slopscanner.recognition

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.core.graphics.createBitmap
import java.io.FileNotFoundException

private const val PAGE = "page="

/** The number in the address of a single page of a PDF, counted from 0. Null for a photo. */
val Uri.pdfPage: Int? get() = fragment?.removePrefix(PAGE)?.toIntOrNull()

/** The addresses of all pages of a [pdf]. */
fun ContentResolver.findPdfPages(pdf: Uri): List<Uri> =
    openPdf(pdf) { renderer -> List(renderer.pageCount) { pdf.buildUpon().fragment("$PAGE$it").build() } }

/** Turns a [page] of a [pdf] into a photo whose longer side has the length [edge]. */
fun ContentResolver.renderPdfPage(pdf: Uri, page: Int, edge: Int): Bitmap = openPdf(pdf) { renderer ->
    renderer.openPage(page).use {
        val scale = edge.toDouble() / maxOf(it.width, it.height)
        createBitmap((it.width * scale).toInt(), (it.height * scale).toInt()).apply {
            eraseColor(Color.WHITE)
            it.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
        }
    }
}

private fun <T> ContentResolver.openPdf(uri: Uri, use: (PdfRenderer) -> T): T {
    val file = openFileDescriptor(uri.buildUpon().fragment(null).build(), "r") ?: throw FileNotFoundException(uri.toString())
    return file.use { PdfRenderer(it).use(use) }
}
