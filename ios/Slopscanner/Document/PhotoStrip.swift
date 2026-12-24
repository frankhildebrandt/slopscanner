import SwiftUI

/// Shows the piece of the photo that belongs to a part of a block of text.
struct PhotoStrip: View {
    /// How large a line of the photo is shown. A long line is scrolled rather than made too small to read.
    private static let lineHeights: ClosedRange<CGFloat> = 14...32
    private static let maxHeight: CGFloat = 220

    let comparison: Comparison
    let part: Int
    @State private var width: CGFloat = 0

    var body: some View {
        PhotoFile(path: comparison.page.photo) { image in
            if let piece = image.cropped(to: box, of: CGFloat(comparison.size.width)) {
                ScrollView([.horizontal, .vertical], showsIndicators: false) {
                    Image(uiImage: piece).resizable().frame(width: box.width * scale, height: box.height * scale)
                }
                .scrollBounceBehavior(.basedOnSize, axes: [.horizontal, .vertical])
                .defaultScrollAnchor(.topLeading)
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: min(box.height * scale, Self.maxHeight))
        .background(.white)
        .clipShape(.rect(cornerRadius: 12))
        .onGeometryChange(for: CGFloat.self, of: \.size.width) { width = $0 }
        .accessibilityLabel(Text(.tabPhoto))
    }

    private var box: CGRect {
        let box = comparison.excerpts[part].box
        return CGRect(x: Int(box.left), y: Int(box.top), width: Int(box.width), height: Int(box.height))
    }

    private var scale: CGFloat {
        let lineHeight = CGFloat(comparison.excerpts[part].lineHeight)
        return min(max(width * lineHeight / box.width, Self.lineHeights.lowerBound), Self.lineHeights.upperBound) / lineHeight
    }
}

private extension UIImage {
    /// The `box` belongs to a photo of the given width.
    func cropped(to box: CGRect, of width: CGFloat) -> UIImage? {
        guard let cgImage else { return nil }
        let ratio = CGFloat(cgImage.width) / width
        return cgImage.cropping(to: box.applying(CGAffineTransform(scaleX: ratio, y: ratio))).map { UIImage(cgImage: $0) }
    }
}
