package io.hildebrandt.slopscanner.export

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import io.hildebrandt.slopscanner.document.MarkdownDocument

/** Opens the system print dialog, which saves the document as PDF or prints it. */
class PdfPrinter(private val context: Context) {
    /** Keeps the page alive until the print service has rendered it. */
    private var page: WebView? = null

    fun print(name: String, markdown: String) {
        page = WebView(context).apply {
            settings.blockNetworkLoads = true
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) = openPrintDialog(name, view)
            }
            loadDataWithBaseURL(null, MarkdownDocument.toHtmlPage(markdown), "text/html", "utf-8", null)
        }
    }

    private fun openPrintDialog(name: String, view: WebView) {
        val attributes = PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build()
        context.getSystemService(PrintManager::class.java)
            .print(name, view.createPrintDocumentAdapter(name), attributes)
    }
}
