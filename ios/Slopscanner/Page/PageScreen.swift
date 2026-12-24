import SwiftUI

/// Shows one page to compare its photo with its text, to correct it, or to turn, replace or delete it.
struct PageScreen: View {
    @Bindable var model: DocumentModel

    private var state: DocumentState { model.state }

    var body: some View {
        VStack(spacing: 0) {
            if state.pages.indices.contains(model.openPage) {
                if model.isEditing { editor } else { page }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.background)
        .navigationTitle(Text(verbatim: state.displayTitle))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItemGroup(placement: .topBarTrailing) {
                if model.isEditing {
                    Button(.done, systemImage: "checkmark") { model.isEditing = false }
                } else {
                    Button(.edit, systemImage: "pencil") { model.show(page: model.openPage, tab: .text, isEditing: true) }
                        .disabled(!state.isIdle)
                    PageMenu(model: model)
                }
            }
        }
        .onDisappear { model.isEditing = false }
    }

    /// Anything but a failure to save can wait until the user is done.
    private var editor: some View {
        let page = state.pages[model.openPage]
        return MarkdownEditor(markdown: page.markdown) { model.document.edit(original: page.original, markdown: $0) }
            .safeAreaBar(edge: .bottom) { if state.notice == .SAVE_FAILED { DocumentNotice(model: model) } }
    }

    @ViewBuilder
    private var page: some View {
        Picker(selection: $model.tab) {
            Text(.tabOriginal).tag(PageTab.photo)
            Text(.tabText).tag(PageTab.text)
            Text(.tabRebuilt).tag(PageTab.rebuilt)
        } label: { EmptyView() }
        .pickerStyle(.segmented)
        .padding(.horizontal, 16)
        .padding(.vertical, 8)
        if state.pages.count > 1 { PageBar(page: $model.openPage, pageCount: state.pages.count) }
        ActivityBar(state: state)
        PagePager(model: model)
            .safeAreaBar(edge: .bottom) {
                DocumentActionBar(model: model) {
                    Button(.readAccurately, systemImage: "pencil.and.scribble") {
                        model.tab = .text
                        model.readAccurately(model.openPage)
                    }
                    .buttonStyle(.glass)
                }
            }
    }
}

/// Turns the pages of a document.
private struct PageBar: View {
    @Binding var page: Int
    let pageCount: Int

    var body: some View {
        HStack(spacing: 16) {
            Button(.previousPage, systemImage: "chevron.left") { page -= 1 }.disabled(page == 0)
            Text(.pageOf(page + 1, pageCount)).font(.subheadline.weight(.medium)).monospacedDigit()
            Button(.nextPage, systemImage: "chevron.right") { page += 1 }.disabled(page >= pageCount - 1)
        }
        .labelStyle(.iconOnly)
        .buttonStyle(.borderless)
        .frame(minHeight: 36)
    }
}
