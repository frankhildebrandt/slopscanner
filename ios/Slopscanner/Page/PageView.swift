import SwiftUI

/// The page as an image, or the original that image was made from: the scan of a page that is set again, and the photo
/// of a scan. Older scans have no photo. A wide page can be split, because it may show an open book.
struct PageView: View {
    let model: DocumentModel
    let index: Int
    let page: DocumentPage
    @State private var showsOriginal = false
    @State private var isSplitting = false

    var body: some View {
        if isSplitting, model.state.isIdle {
            PhotoFile(path: page.uncut, maxEdge: 2000) { image in
                SplitView(image: image, page: page, document: model.document) { isSplitting = false }
            }
        } else {
            image
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .overlay(alignment: .bottomTrailing) { if model.image == .rebuilt || page.raw != nil { originalButton } }
        }
    }

    @ViewBuilder
    private var image: some View {
        if model.image == .rebuilt, !showsOriginal {
            RebuiltView(page: page, style: model.state.style, document: model.document)
        } else if model.image == .scan, showsOriginal, let raw = page.raw {
            PhotoFile(path: raw) { image in ZoomedPage { PhotoOnSheet(image: image, format: nil) } }
        } else {
            cleanPage
        }
    }

    private var originalButton: some View {
        Button(showsOriginal ? model.image.label : .original) { showsOriginal.toggle() }.buttonStyle(.glass).padding(16)
    }

    private var cleanPage: some View {
        PhotoFile(path: page.photo) { image in
            ZoomedPage {
                PhotoOnSheet(image: image, format: model.state.style.format) {
                    if let position = model.state.readingPosition(index: Int32(index)) { ReadingLine(position: CGFloat(position)) }
                }
            }
            .overlay(alignment: .bottomLeading) {
                if model.state.isIdle, image.size.width > image.size.height {
                    Button(.splitPage) { isSplitting = true }.buttonStyle(.glass).padding(16)
                }
            }
        }
    }
}

/// Something that can be enlarged, with some space around it.
struct ZoomedPage<Page: View>: View {
    @ViewBuilder let page: Page

    var body: some View {
        ZoomView { page.padding(16).frame(maxWidth: .infinity, maxHeight: .infinity) }
            .background(Color.containerHigh)
            .clipped()
    }
}
