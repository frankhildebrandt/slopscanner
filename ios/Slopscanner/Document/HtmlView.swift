import ScannerCore
import SwiftUI
import WebKit

/// Shows formatted text and comes back to where it was scrolled to. Links to pages and blocks are passed on, all
/// others do nothing. The only script is the one of the app, because HTML in the text of a page is escaped.
struct HtmlView: UIViewRepresentable {
    let html: String
    @Binding var offset: CGFloat
    var onPage: (Int) -> Void = { _ in }
    var onBlock: (BlockPlace) -> Void = { _ in }

    func makeUIView(context: Context) -> WKWebView {
        let view = WKWebView()
        view.isOpaque = false
        view.backgroundColor = .clear
        view.allowsLinkPreview = false
        view.navigationDelegate = context.coordinator
        view.scrollView.delegate = context.coordinator
        return view
    }

    func updateUIView(_ view: WKWebView, context: Context) {
        context.coordinator.parent = self
        context.coordinator.show(html, in: view)
    }

    func makeCoordinator() -> Coordinator { Coordinator(parent: self) }

    /// Only follows the scrolling while a document is shown, because loading one resets it.
    final class Coordinator: NSObject, WKNavigationDelegate, UIScrollViewDelegate {
        var parent: HtmlView
        private var shownHtml: String?
        private var isLoading = false

        init(parent: HtmlView) {
            self.parent = parent
        }

        func show(_ html: String, in view: WKWebView) {
            guard html != shownHtml else { return }
            shownHtml = html
            isLoading = true
            view.loadHTMLString(html, baseURL: nil)
        }

        func webView(_ view: WKWebView, decidePolicyFor action: WKNavigationAction) async -> WKNavigationActionPolicy {
            guard let url = action.request.url, url.scheme != "about" else { return .allow }
            let target = url.absoluteString.drop { $0 != ":" }.dropFirst()
            switch url.scheme {
            case ScannerCore.document.PAGE_LINK_SCHEME: Int(target).map(parent.onPage)
            case ScannerCore.document.BLOCK_LINK_SCHEME: parent.onBlock(BlockPlace.Companion.shared.parse(text: String(target)))
            default: break
            }
            return .cancel
        }

        func webView(_ view: WKWebView, didFinish navigation: WKNavigation!) {
            view.scrollView.contentOffset.y = parent.offset
            isLoading = false
        }

        func scrollViewDidScroll(_ view: UIScrollView) {
            if !isLoading, view.isDragging || view.isDecelerating { parent.offset = view.contentOffset.y }
        }
    }
}
