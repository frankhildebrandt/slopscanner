import SwiftUI

extension CGPoint {
    func distance(to other: CGPoint) -> CGFloat { hypot(other.x - x, other.y - y) }

    func moved(to target: CGPoint, share: CGFloat) -> CGPoint {
        CGPoint(x: x + (target.x - x) * share, y: y + (target.y - y) * share)
    }
}

extension CGSize {
    /// The largest place for something of the shape of `content`, in the middle.
    func frame(fitting content: CGSize) -> CGRect {
        let scale = min(width / content.width, height / content.height)
        let size = CGSize(width: content.width * scale, height: content.height * scale)
        return CGRect(origin: CGPoint(x: (width - size.width) / 2, y: (height - size.height) / 2), size: size)
    }
}

extension CGRect {
    /// Clockwise from the top left.
    var corners: [CGPoint] {
        [CGPoint(x: minX, y: minY), CGPoint(x: maxX, y: minY), CGPoint(x: maxX, y: maxY), CGPoint(x: minX, y: maxY)]
    }
}

extension ProjectionTransform {
    /// Draws an image so that four of its points come to lie on four others.
    init(mapping from: [CGPoint], to target: [CGPoint]) {
        self = ProjectionTransform(unitSquareTo: from).inverted().concatenating(ProjectionTransform(unitSquareTo: target))
    }

    /// Follows Paul Heckbert, "Fundamentals of Texture Mapping and Image Warping", section 2.2.3.
    private init(unitSquareTo corners: [CGPoint]) {
        let (p0, p1, p2, p3) = (corners[0], corners[1], corners[2], corners[3])
        let (dx1, dx2, sx) = (p1.x - p2.x, p3.x - p2.x, p0.x - p1.x + p2.x - p3.x)
        let (dy1, dy2, sy) = (p1.y - p2.y, p3.y - p2.y, p0.y - p1.y + p2.y - p3.y)
        let determinant = dx1 * dy2 - dx2 * dy1
        self.init()
        m13 = (sx * dy2 - dx2 * sy) / determinant
        m23 = (dx1 * sy - sx * dy1) / determinant
        m11 = p1.x - p0.x + m13 * p1.x
        m12 = p1.y - p0.y + m13 * p1.y
        m21 = p3.x - p0.x + m23 * p3.x
        m22 = p3.y - p0.y + m23 * p3.y
        m31 = p0.x
        m32 = p0.y
    }
}
