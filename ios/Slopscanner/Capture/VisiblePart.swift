import UIKit
import VideoToolbox

extension UIImage {
    /// A copy of the middle in another shape, which is what a screen shows that is filled by the picture. The `aspect` is the width
    /// divided by the height.
    func cut(to aspect: CGFloat, maxEdge: CGFloat = .infinity) -> UIImage {
        let part = CGSize(width: min(size.width, size.height * aspect), height: min(size.height, size.width / aspect))
        let scale = min(1, maxEdge / max(part.width, part.height))
        let target = CGSize(width: (part.width * scale).rounded(), height: (part.height * scale).rounded())
        let whole = CGSize(width: size.width * scale, height: size.height * scale)
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        format.preferredRange = .standard
        return UIGraphicsImageRenderer(size: target, format: format).image { _ in
            draw(in: CGRect(origin: CGPoint(x: (target.width - whole.width) / 2, y: (target.height - whole.height) / 2), size: whole))
        }
    }
}

extension CVPixelBuffer {
    /// A small copy. The camera only has a few buffers and stops if they are kept, and Kotlin keeps what it gets until it cleans up.
    func smallImage(aspect: CGFloat) -> UIImage? {
        var image: CGImage?
        VTCreateCGImageFromCVPixelBuffer(self, options: nil, imageOut: &image)
        return image.map { UIImage(cgImage: $0).cut(to: aspect, maxEdge: CameraView.maxEdge) }
    }
}
