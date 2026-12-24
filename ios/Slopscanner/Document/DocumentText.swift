import ScannerCore
import SwiftUI

/// The text of all pages to read and copy from. Every page begins with a link that opens it for editing and shows
/// the printed page number, which is needed to quote from a book.
struct DocumentText: View {
    let model: DocumentModel
    @Binding var offset: CGFloat

    var body: some View {
        let state = model.state
        if let reading = state.activity.accurateReading {
            ReadingView(state: state, reading: reading)
        } else {
            VStack(spacing: 0) {
                if state.isIdle, let page = state.pages.firstIndex(where: \.isUncertain) {
                    AccurateSuggestion { model.readAccurately(page) }
                }
                HtmlView(html: html(state.pages), offset: $offset, onPage: edit, onBlock: model.compare)
            }
        }
    }

    private func html(_ pages: [DocumentPage]) -> String {
        ScannerCore.document.renderPages(pages: pages.map(\.markdown), hint: String(localized: .compareHint)) { index in
            let number = Int(pages[Int(index)].number ?? index + 1)
            return ScannerCore.document.PageLabel(heading: String(localized: .editPage(number)), number: String(number))
        }
    }

    private func edit(_ page: Int) {
        if model.state.isIdle { model.show(page: page, tab: .text, isEditing: true) }
    }
}

/// Offers to read handwriting with the language model.
struct AccurateSuggestion: View {
    let onAccept: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(.suggestionTitle).font(.headline)
            Text(.suggestionDescription).font(.subheadline)
            Button(.readAccurately, action: onAccept).fontWeight(.semibold).frame(maxWidth: .infinity, alignment: .trailing)
        }
        .padding(16)
        .background(Color.container, in: .rect(cornerRadius: 24))
        .padding(16)
    }
}
