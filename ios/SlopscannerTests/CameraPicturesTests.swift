import CoreVideo
import Testing
import UIKit
@testable import Slopscanner

/// The camera only has a few buffers. If they are not given back at once, it stops.
struct CameraPicturesTests {
    @Test func thePictureForTheGuideDoesNotKeepTheBufferOfTheCamera() throws {
        var created: CVPixelBuffer?
        CVPixelBufferCreate(nil, 1512, 2016, kCVPixelFormatType_32BGRA, [kCVPixelBufferIOSurfacePropertiesKey: [:]] as CFDictionary, &created)
        let buffer = try #require(created)
        let before = CFGetRetainCount(buffer)
        let views = autoreleasepool {
            (0..<5).map { _ in CameraView(image: buffer.smallImage(aspect: 0.5)!, time: 0, light: 8, isFocused: true, isAtNearLimit: false) }
        }
        #expect(views.count == 5)
        #expect(CFGetRetainCount(buffer) == before)
    }

    @Test func aPhotoIsCutToWhatAScreenShows() {
        let photo = UIGraphicsImageRenderer(size: CGSize(width: 60, height: 80), format: .init(for: .init(displayScale: 1))).image { context in
            UIColor.red.setFill()
            context.fill(CGRect(x: 0, y: 0, width: 60, height: 80))
            UIColor.white.setFill()
            context.fill(CGRect(x: 10, y: 0, width: 40, height: 80))
        }
        let part = photo.cut(to: 0.5)
        #expect(part.size == CGSize(width: 40, height: 80))
        #expect(part.colorAtLeftEdge == [255, 255, 255])
    }
}

private extension UIImage {
    var colorAtLeftEdge: [UInt8] {
        var pixel = [UInt8](repeating: 0, count: 4)
        let context = CGContext(
            data: &pixel, width: 1, height: 1, bitsPerComponent: 8, bytesPerRow: 4,
            space: CGColorSpace(name: CGColorSpace.sRGB)!, bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue
        )
        context?.draw(cgImage!, in: CGRect(origin: .zero, size: size))
        return Array(pixel.prefix(3))
    }
}
