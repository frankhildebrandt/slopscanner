package io.hildebrandt.slopscanner.export

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import io.hildebrandt.slopscanner.document.MarkdownDocument
import io.hildebrandt.slopscanner.page.PageFormat

/** Books up to this width in millimeters are closer to A5 than to B5. */
private const val MAX_A5_WIDTH = 150

/** Opens the system print dialog, which saves the document as PDF or prints it. */
class PdfPrinter(private val context: Context) {
    /** Keeps the page alive until the print service has rendered it. */
    private var page: WebView? = null

    fun print(name: String, markdown: String, format: PageFormat) {
        page = WebView(context).apply {
            settings.blockNetworkLoads = true
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) = openPrintDialog(name, view, format)
            }
            loadDataWithBaseURL(null, MarkdownDocument.toHtmlPage(markdown), "text/html", "utf-8", null)
        }
    }

    private fun openPrintDialog(name: String, view: WebView, format: PageFormat) {
        val attributes = PrintAttributes.Builder().setMediaSize(format.toMediaSize()).build()
        context.getSystemService(PrintManager::class.java)
            .print(name, view.createPrintDocumentAdapter(name), attributes)
    }
}

/** The print dialog only knows standard sizes, so a book is put on the most similar one. */
private fun PageFormat.toMediaSize(): PrintAttributes.MediaSize = when (this) {
    PageFormat.A3 -> PrintAttributes.MediaSize.ISO_A3
    PageFormat.A4 -> PrintAttributes.MediaSize.ISO_A4
    PageFormat.A5 -> PrintAttributes.MediaSize.ISO_A5
    PageFormat.A6 -> PrintAttributes.MediaSize.ISO_A6
    PageFormat.LETTER -> PrintAttributes.MediaSize.NA_LETTER
    PageFormat.LEGAL -> PrintAttributes.MediaSize.NA_LEGAL
    else -> if (width < MAX_A5_WIDTH) PrintAttributes.MediaSize.ISO_A5 else PrintAttributes.MediaSize.ISO_B5
}
