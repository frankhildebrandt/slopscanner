import ScannerCore
import WebKit

/// Passes links to pages and blocks on. All others do nothing.
@MainActor
final class LinkFollower: WebPage.NavigationDeciding {
    var onPage: (Int) -> Void = { _ in }
    var onEdit: (Int) -> Void = { _ in }
    var onBlock: (BlockPlace) -> Void = { _ in }

    func decidePolicy(
        for action: WebPage.NavigationAction, preferences: inout WebPage.NavigationPreferences
    ) async -> WKNavigationActionPolicy {
        guard let url = action.request.url, url.scheme != "about" else { return .allow }
        let target = url.absoluteString.drop { $0 != ":" }.dropFirst()
        switch url.scheme {
        case ScannerCore.document.PAGE_LINK_SCHEME: Int(target).map(onPage)
        case ScannerCore.document.EDIT_LINK_SCHEME: Int(target).map(onEdit)
        case ScannerCore.document.BLOCK_LINK_SCHEME: onBlock(BlockPlace.Companion.shared.parse(text: String(target)))
        default: break
        }
        return .cancel
    }
}
