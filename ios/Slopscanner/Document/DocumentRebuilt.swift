import SwiftUI

/// All pages as they look when they are set again, one below the other. A tap opens a page to enlarge it.
struct DocumentRebuilt: View {
    /// Sharp enough for the width of a phone. A page has to be opened to look at it in its full size.
    private static let maxEdge: Int32 = 1600
    private static let a4Ratio: CGFloat = 210 / 297

    let model: DocumentModel

    var body: some View {
        let state = model.state
        if let reading = state.activity.accurateReading {
            ReadingView(state: state, reading: reading)
        } else if state.activity.fastPage == nil {
            ScrollView {
                LazyVStack(spacing: 16) {
                    ForEach(Array(state.pages.enumerated()), id: \.element.original) { index, page in tile(index, page) }
                }
                .padding(16)
            }
        }
    }

    /// As large as an A4 page until it is ready, so that not all pages are set again at once.
    private func tile(_ index: Int, _ page: DocumentPage) -> some View {
        let style = model.state.style
        return Button { model.show(page: index, tab: .rebuilt) } label: {
            RebuiltPage(page: page, look: style.look, document: model.document, maxEdge: Self.maxEdge) { image in
                if let image {
                    PhotoOnSheet(image: image, format: style.format)
                        .overlay { Rectangle().stroke(Color.outline, lineWidth: 0.5) }
                        .shadow(color: .black.opacity(0.12), radius: 3, y: 1)
                } else {
                    Rebuilding().background(Color.container.opacity(0.5)).aspectRatio(Self.a4Ratio, contentMode: .fit)
                }
            }
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Text(.pageNumber(index + 1)))
    }
}
