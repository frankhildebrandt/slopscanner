import SwiftUI
import WebKit

/// Shows formatted text on a page that outlives this view. The only script is the one of the app, because HTML in the
/// text of a page is escaped.
struct HtmlView: View {
    let html: String
    @Bindable var page: HtmlPage
    var onPage: (Int) -> Void = { _ in }
    var onEdit: (Int) -> Void = { _ in }
    var onBlock: (BlockPlace) -> Void = { _ in }

    var body: some View {
        WebView(page.web)
            .webViewContentBackground(.hidden)
            .webViewLinkPreviews(.disabled)
            .scrollEdgeEffectStyle(.soft, for: .bottom)
            .webViewScrollPosition($page.position)
            .webViewOnScrollGeometryChange(for: CGFloat.self, of: \.contentOffset.y) { _, offset in page.remember(offset) }
            .onChange(of: page.web.isLoading) { _, isLoading in
                if !isLoading { page.restore() }
            }
            .onChange(of: html, initial: true) { page.show(html) }
            .onAppear {
                page.links.onPage = onPage
                page.links.onEdit = onEdit
                page.links.onBlock = onBlock
            }
    }
}
