import ScannerCore
import SwiftUI

/// The formatted text of a page, with the offer to read it again if it is probably wrong.
struct PageText: View {
    let model: DocumentModel
    let index: Int
    let page: DocumentPage
    @State private var text = HtmlPage()

    var body: some View {
        VStack(spacing: 0) {
            if page.isUncertain, model.state.isIdle { AccurateSuggestion { model.readAccurately(index) } }
            if page.markdown.allSatisfy(\.isWhitespace), !page.isUncertain {
                Text(.noText).padding(24).frame(maxHeight: .infinity, alignment: .top)
            } else {
                HtmlView(html: html, page: text, onBlock: model.compare)
            }
        }
    }

    private var html: String {
        ScannerCore.document.renderPage(markdown: page.markdown, index: Int32(index), hint: String(localized: .compareHint))
    }
}
