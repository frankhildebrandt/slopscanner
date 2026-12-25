import ScannerCore
import SwiftUI

/// Shows the page as it looks when it is set again. It can be enlarged.
struct RebuiltView: View {
    let page: DocumentPage
    let style: PageStyle
    let document: OpenDocument

    var body: some View {
        RebuiltPage(page: page, look: style.look, document: document) { image in
            if let image { ZoomedPage { PhotoOnSheet(image: image, format: style.format) } } else { Rebuilding() }
        }
    }
}

/// Sets a page again, which takes a moment. There is no image until then. It gets as large as its photo, but not larger than the longest edge.
struct RebuiltPage<Content: View>: View {
    private struct Request: Equatable {
        let page: DocumentPage
        let look: PageLook
    }

    let page: DocumentPage
    let look: PageLook
    let document: OpenDocument
    var maxEdge: Int32?
    @ViewBuilder let content: (UIImage?) -> Content
    @State private var image: UIImage?

    var body: some View {
        ZStack { content(image) }
            .task(id: Request(page: page, look: look)) { image = try? await document.rebuild(page: page, maxEdge: maxEdge).image }
    }
}

struct Rebuilding: View {
    var body: some View {
        VStack(spacing: 16) {
            ProgressView()
            Text(.rebuilding)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}
