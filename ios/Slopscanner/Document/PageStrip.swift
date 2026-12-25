import SwiftUI

/// Tells how many pages there are and lets the user add some. Only several ones can be put in another order.
struct PageStripHeader: View {
    let model: DocumentModel
    @State private var source: PageSource?

    var body: some View {
        let count = model.state.pages.count
        HStack(spacing: 20) {
            Text(.pageCount(count)).font(.headline).frame(maxWidth: .infinity, alignment: .leading)
            if count > 1 { Button(.arrange) { model.isArranging = true } }
            Menu { PageSourceButtons(source: $source) } label: { Label(.addPage, systemImage: "plus").labelStyle(.iconOnly).frame(minWidth: 32, minHeight: 32) }
                .disabled(!model.state.isIdle)
        }
        .fontWeight(.semibold)
        .padding(.horizontal, 16)
        .pageSource($source) { model.document.addPages(pages: $0, replaced: []) }
    }
}

/// All pages side by side, so that there is still room below them. A single page is shown large.
struct PageStrip: View {
    /// The room for the number below a page.
    private static let numberHeight: CGFloat = 28

    let model: DocumentModel

    var body: some View {
        let pages = model.state.pages
        let isSingle = pages.count == 1
        let width: CGFloat = isSingle ? 260 : 112
        ScrollView(.horizontal, showsIndicators: false) {
            LazyHStack(alignment: .bottom, spacing: 12) {
                ForEach(Array(pages.enumerated()), id: \.element.original) { index, page in
                    Button { model.show(page: index) } label: { PageTile(model: model, index: index, page: page, isLarge: isSingle).frame(width: width) }
                        .buttonStyle(.plain)
                        .accessibilityLabel(Text(.pageNumber(index + 1)))
                }
            }
            .padding(.horizontal, 16)
        }
        .defaultScrollAnchor(isSingle ? .center : .leading, for: .alignment)
        .scrollClipDisabled()
        .frame(height: width / PageTile.a4Ratio + Self.numberHeight)
    }
}
