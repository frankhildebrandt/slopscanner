import SwiftUI

/// Lets the user correct the text of the open page. Every change is saved at once.
struct EditorSheet: View {
    let model: DocumentModel
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let page = model.state.pages[model.openPage]
        NavigationStack {
            MarkdownEditor(markdown: page.markdown) { model.document.edit(original: page.original, markdown: $0) }
                .safeAreaBar(edge: .bottom) { if model.state.notice == .SAVE_FAILED { DocumentNotice(model: model) } }
                .background(Color.background)
                .navigationTitle(Text(.pageNumber(model.openPage + 1)))
                .navigationBarTitleDisplayMode(.inline)
                .toolbar { ToolbarItem(placement: .confirmationAction) { Button(.done) { dismiss() } } }
        }
    }
}
