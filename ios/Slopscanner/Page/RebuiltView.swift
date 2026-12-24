import ScannerCore
import SwiftUI

/// Shows the page as it looks when it is set again, which takes a moment.
struct RebuiltView: View {
    private struct Request: Equatable {
        let page: DocumentPage
        let look: PageLook
    }

    let page: DocumentPage
    let style: PageStyle
    let document: OpenDocument
    @State private var image: UIImage?

    var body: some View {
        Group {
            if let image {
                ZoomedPage { PhotoOnSheet(image: image, format: style.format) }
            } else {
                VStack(spacing: 16) {
                    ProgressView()
                    Text(.rebuilding)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .task(id: Request(page: page, look: style.look)) { image = try? await document.rebuild(page: page).image }
    }
}
