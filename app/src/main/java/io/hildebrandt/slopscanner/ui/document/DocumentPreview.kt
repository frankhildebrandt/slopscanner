package io.hildebrandt.slopscanner.ui.document

import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.viewinterop.AndroidView
import io.hildebrandt.slopscanner.document.MarkdownDocument

/** Shows the formatted document. Links do nothing and nothing is loaded from the network. */
@Composable
fun DocumentPreview(markdown: String, modifier: Modifier = Modifier) {
    val page = remember(markdown) { MarkdownDocument.toHtmlPage(markdown) }
    AndroidView(
        modifier = modifier.clipToBounds(),
        factory = { context ->
            WebView(context).apply {
                settings.blockNetworkLoads = true
                webViewClient = InertWebViewClient
            }
        },
        update = { view ->
            if (view.tag != page) {
                view.tag = page
                view.loadDataWithBaseURL(null, page, "text/html", "utf-8", null)
            }
        },
    )
}

private object InertWebViewClient : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
}
