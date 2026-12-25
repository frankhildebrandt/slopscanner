package io.hildebrandt.slopscanner.ui.document

import android.annotation.SuppressLint
import android.graphics.Color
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
import io.hildebrandt.slopscanner.document.BLOCK_LINK_SCHEME
import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.document.EDIT_LINK_SCHEME
import io.hildebrandt.slopscanner.document.PAGE_LINK_SCHEME
import io.hildebrandt.slopscanner.document.scrollToPage

/**
 * Shows formatted text and comes back to where it was scrolled to, unless it is to begin at the [startPage], which is
 * [onStarted] then. Links to pages and blocks are passed on, all others do nothing. Nothing is loaded from the network, and the only script is the one of the app,
 * because HTML in the text of a page is escaped.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HtmlView(
    html: String,
    modifier: Modifier = Modifier,
    startPage: Int? = null,
    onStarted: () -> Unit = {},
    onPage: (Int) -> Unit = {},
    onEdit: (page: Int) -> Unit = {},
    onBlock: (BlockPlace) -> Unit = {},
) {
    val scroll = rememberSaveable { mutableIntStateOf(0) }
    val links by rememberUpdatedState(HtmlLinks(onPage, onEdit, onBlock))
    val currentStartPage by rememberUpdatedState(startPage)
    val currentOnStarted by rememberUpdatedState(onStarted)
    AndroidView(
        modifier = modifier.clipToBounds(),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(Color.TRANSPARENT)
                settings.blockNetworkLoads = true
                settings.javaScriptEnabled = true
                webViewClient = HtmlClient(scroll, { links }, { currentStartPage?.also { currentOnStarted() } })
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

private class HtmlLinks(val onPage: (Int) -> Unit, val onEdit: (page: Int) -> Unit, val onBlock: (BlockPlace) -> Unit)

/** Only follows the scrolling while a document is shown, because loading one resets it. */
private class HtmlClient(
    private val scroll: MutableIntState,
    private val links: () -> HtmlLinks,
    private val takeStartPage: () -> Int?,
) : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val target = request.url.schemeSpecificPart
        when (request.url.scheme) {
            PAGE_LINK_SCHEME -> links().onPage(target.toInt())
            EDIT_LINK_SCHEME -> links().onEdit(target.toInt())
            BLOCK_LINK_SCHEME -> links().onBlock(BlockPlace.parse(target))
        }
        return true
    }

    override fun onPageCommitVisible(view: WebView, url: String) {
        view.scrollTo(0, scroll.intValue)
        view.setOnScrollChangeListener { _, _, y, _, _ -> scroll.intValue = y }
    }

    override fun onPageFinished(view: WebView, url: String) {
        takeStartPage()?.let { view.evaluateJavascript(scrollToPage(it), null) }
    }
}
