package io.hildebrandt.slopscanner.ui.document

import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.viewinterop.AndroidView
import io.hildebrandt.slopscanner.document.PAGE_LINK_SCHEME

/**
 * Shows formatted text and comes back to where it was scrolled to. Links to pages are passed on, all
 * others do nothing. Nothing is loaded from the network.
 */
@Composable
fun HtmlView(html: String, modifier: Modifier = Modifier, onPage: (Int) -> Unit = {}) {
    val scroll = rememberSaveable { mutableIntStateOf(0) }
    val currentOnPage by rememberUpdatedState(onPage)
    AndroidView(
        modifier = modifier.clipToBounds(),
        factory = { context ->
            WebView(context).apply {
                settings.blockNetworkLoads = true
                webViewClient = PageLinkClient(scroll) { currentOnPage(it) }
            }
        },
        update = { view ->
            if (view.tag != html) {
                view.tag = html
                view.setOnScrollChangeListener(null)
                view.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
            }
        },
    )
}

/** Only follows the scrolling while a document is shown, because loading one resets it. */
private class PageLinkClient(private val scroll: MutableIntState, private val onPage: (Int) -> Unit) : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (request.url.scheme == PAGE_LINK_SCHEME) onPage(request.url.schemeSpecificPart.toInt())
        return true
    }

    override fun onPageCommitVisible(view: WebView, url: String) {
        view.scrollTo(0, scroll.intValue)
        view.setOnScrollChangeListener { _, _, y, _, _ -> scroll.intValue = y }
    }
}
