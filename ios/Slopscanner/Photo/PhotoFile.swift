import ImageIO
import SwiftUI

/// Loads a photo in the background, not larger than necessary. The last one stays visible until the next has arrived.
struct PhotoFile<Content: View>: View {
    let path: FilePath
    var maxEdge: Int?
    @ViewBuilder let content: (UIImage) -> Content
    @State private var image: UIImage?

    var body: some View {
        ZStack { if let image { content(image) } }
            .task(id: path) {
                let url = path.url
                image = await Task.detached { UIImage.load(url, maxEdge: maxEdge) }.value
            }
    }
}

private extension UIImage {
    static func load(_ file: URL, maxEdge: Int?) -> UIImage? {
        guard let maxEdge else { return UIImage(contentsOfFile: file.path)?.preparingForDisplay() }
        let options = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceThumbnailMaxPixelSize: maxEdge,
            kCGImageSourceShouldCacheImmediately: true,
        ] as CFDictionary
        guard let source = CGImageSourceCreateWithURL(file as CFURL, nil),
              let thumbnail = CGImageSourceCreateThumbnailAtIndex(source, 0, options) else { return nil }
        return UIImage(cgImage: thumbnail)
    }
}
