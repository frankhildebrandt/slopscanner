import SwiftUI

/// The clean page or the photo it was made from.
private enum Version {
    case scan
    case raw
}

/// The page as an image. A wide one can be split, because it may show an open book.
struct PagePhoto: View {
    let model: DocumentModel
    let index: Int
    let page: DocumentPage
    @State private var version = Version.scan
    @State private var isSplitting = false

    var body: some View {
        if isSplitting, model.state.isIdle {
            PhotoFile(path: page.uncut, maxEdge: 2000) { image in
                SplitView(image: image, page: page, document: model.document) { isSplitting = false }
            }
        } else {
            VStack(spacing: 0) {
                if page.raw != nil { versionSwitch }
                if let raw = page.raw, version == .raw {
                    PhotoFile(path: raw) { image in ZoomedPage { PhotoOnSheet(image: image, format: nil) } }
                } else {
                    cleanPage
                }
            }
        }
    }

    private var versionSwitch: some View {
        Picker(selection: $version) {
            Text(.versionScan).tag(Version.scan)
            Text(.versionRaw).tag(Version.raw)
        } label: { EmptyView() }
        .pickerStyle(.segmented)
        .fixedSize()
        .padding(.vertical, 8)
    }

    private var cleanPage: some View {
        PhotoFile(path: page.photo) { image in
            ZoomedPage {
                PhotoOnSheet(image: image, format: model.state.style.format) {
                    if let position = model.state.readingPosition(index: Int32(index)) { ReadingLine(position: CGFloat(position)) }
                }
            }
            .overlay(alignment: .bottom) {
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
