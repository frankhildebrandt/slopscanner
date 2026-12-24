import SwiftUI

/// Outlines a page in a photo first and then stretches it to its true shape.
struct CutOut: View, Animatable {
    let image: UIImage
    let outline: [CGPoint]
    var share: Double

    var animatableData: Double {
        get { share }
        set { share = newValue }
    }

    var body: some View {
        GeometryReader { space in
            let page = zip(startCorners(in: space.size), endCorners(in: space.size)).map { $0.moved(to: $1, share: share) }
            let shape = Path { $0.addLines(page); $0.closeSubpath() }
            let photo = Image(uiImage: image).resizable()
                .frame(width: image.size.width, height: image.size.height)
                .projectionEffect(ProjectionTransform(mapping: outline, to: page))
            ZStack(alignment: .topLeading) {
                photo.opacity(1 - share)
                photo.frame(width: space.size.width, height: space.size.height, alignment: .topLeading).mask { shape }
                shape.stroke(Color.highlight, lineWidth: 3).opacity(1 - share)
            }
            .frame(width: space.size.width, height: space.size.height, alignment: .topLeading)
        }
        .clipped()
    }

    private func startCorners(in space: CGSize) -> [CGPoint] {
        let frame = space.frame(fitting: image.size)
        let scale = frame.width / image.size.width
        return outline.map { CGPoint(x: frame.minX + $0.x * scale, y: frame.minY + $0.y * scale) }
    }

    private func endCorners(in space: CGSize) -> [CGPoint] {
        let page = CGSize(width: outline[0].distance(to: outline[1]), height: outline[0].distance(to: outline[3]))
        return space.frame(fitting: page).corners
    }
}
