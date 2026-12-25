import SwiftUI

/// Shows the image of one page to look at it closely, to find a route on it, and to correct, turn, replace or delete it.
struct PageScreen: View {
    @Bindable var model: DocumentModel

    private var state: DocumentState { model.state }

    var body: some View {
        VStack(spacing: 0) {
            if state.pages.indices.contains(model.openPage) {
                ActivityBar(state: state)
                PagePager(model: model)
                if state.pages.count > 1 { PageBar(page: $model.openPage, pageCount: state.pages.count) }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Color.background)
        .navigationTitle(Text(verbatim: state.displayTitle))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { ToolbarItem(placement: .topBarTrailing) { PageMenu(model: model) } }
        .safeAreaBar(edge: .bottom) {
            DocumentActionBar(model: model) {
                Button(.edit, systemImage: "pencil") { model.edit(page: model.openPage) }.buttonStyle(.glass)
                Button(.readAccurately, systemImage: "pencil.and.scribble") { model.readAccurately(model.openPage) }.glassButton(isProminent: true)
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
