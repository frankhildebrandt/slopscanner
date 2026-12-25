import ScannerCore
import SwiftUI

/// The text of all pages to read and copy from. Above every page are links to its image and its editor, and the printed
/// page number, which is needed to quote from a book. After the language model has read a page, the text begins there.
struct DocumentText: View {
    let model: DocumentModel

    var body: some View {
        let state = model.state
        if let reading = state.activity.accurateReading {
            ReadingView(state: state, reading: reading)
                .onAppear { model.text.startPage = reading.page }
        } else {
            VStack(spacing: 0) {
                if state.isIdle, let page = state.pages.firstIndex(where: \.isUncertain) {
                    AccurateSuggestion { model.readAccurately(page) }
                }
                HtmlView(
                    html: html(state), page: model.text, onPage: { model.show(page: $0) }, onEdit: model.edit, onBlock: model.compare
                )
            }
        }
    }

    private func html(_ state: DocumentState) -> String {
        ScannerCore.session.renderText(state: state, hint: String(localized: .compareHint)) { index in
            let number = Int(state.pages[Int(index)].number ?? index + 1)
            return ScannerCore.document.PageLabel(
                title: String(localized: .pageNumber(number)),
                original: String(localized: .original),
                edit: String(localized: .edit),
                number: String(number)
            )
        }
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
