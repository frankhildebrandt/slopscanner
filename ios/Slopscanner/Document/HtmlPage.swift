import ScannerCore
import SwiftUI
import WebKit

/// Formatted text that stays loaded and keeps its place while it is not visible.
@MainActor
@Observable
final class HtmlPage {
    var position = ScrollPosition()
    /// The page to scroll to as soon as the text is there.
    var startPage: Int?
    let links: LinkFollower
    let web: WebPage
    private var html: String?
    private var offset: CGFloat = 0
    private var isRestored = false

    init() {
        links = LinkFollower()
        web = WebPage(navigationDecider: links)
    }

    func show(_ html: String) {
        guard html != self.html else { return scrollToStartPage() }
        self.html = html
        isRestored = false
        web.load(html: html)
    }

    /// Loading resets the scrolling, for example after a correction.
    func restore() {
        position.scrollTo(y: offset)
        isRestored = true
        scrollToStartPage()
    }

    private func scrollToStartPage() {
        guard let page = startPage else { return }
        startPage = nil
        Task { _ = try? await web.callJavaScript(ScannerCore.document.scrollToPage(index: Int32(page))) }
    }

    func remember(_ offset: CGFloat) {
        if isRestored { self.offset = offset }
    }
}
