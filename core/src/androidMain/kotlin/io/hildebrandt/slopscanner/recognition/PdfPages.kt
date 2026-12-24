package io.hildebrandt.slopscanner.recognition

import android.content.ContentResolver
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.core.graphics.createBitmap
import io.hildebrandt.slopscanner.page.Photo
import java.io.FileNotFoundException

/** All pages of a [pdf]. */
fun ContentResolver.findPdfPages(pdf: Uri): List<PhotoSource> =
    openPdf(pdf) { renderer -> List(renderer.pageCount) { PhotoSource(pdf.toString(), it) } }

/** Turns a [page] of a [pdf] into a photo whose longer side has the length [edge]. */
internal fun ContentResolver.renderPdfPage(pdf: Uri, page: Int, edge: Int): Photo = openPdf(pdf) { renderer ->
    renderer.openPage(page).use {
        val scale = edge.toDouble() / maxOf(it.width, it.height)
        createBitmap((it.width * scale).toInt(), (it.height * scale).toInt()).apply {
            eraseColor(Color.WHITE)
            it.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
        }
    }
}

private fun <T> ContentResolver.openPdf(uri: Uri, use: (PdfRenderer) -> T): T {
    val file = openFileDescriptor(uri, "r") ?: throw FileNotFoundException(uri.toString())
    return file.use { PdfRenderer(it).use(use) }
}
