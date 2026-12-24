import SwiftUI

/// Shows a photo. If a page is being cut out of it, that is outlined first and then stretched to its true shape.
struct PreparedPhoto: View {
    let preparation: Preparation
    @State private var stretch = 0.0

    var body: some View {
        let image = preparation.image.image
        if let outline = preparation.outline {
            CutOut(image: image, outline: outline.corners.map { CGPoint(x: $0.x, y: $0.y) }, stretch: stretch)
                .onAppear { withAnimation(.easeInOut(duration: 0.65).delay(0.25)) { stretch = 1 } }
        } else {
            Image(uiImage: image).resizable().scaledToFit()
        }
    }
}

/// A photo on the way from showing the outline of a page to showing nothing but the page.
private struct CutOut: View, Animatable {
    let image: UIImage
    let outline: [CGPoint]
    var stretch: Double

    var animatableData: Double {
        get { stretch }
        set { stretch = newValue }
    }

    var body: some View {
        GeometryReader { space in
            let page = zip(startCorners(in: space.size), endCorners(in: space.size)).map { $0.moved(to: $1, share: stretch) }
            let shape = Path { $0.addLines(page); $0.closeSubpath() }
            let photo = Image(uiImage: image).resizable()
                .frame(width: image.size.width, height: image.size.height)
                .projectionEffect(ProjectionTransform(mapping: outline, to: page))
            ZStack(alignment: .topLeading) {
                photo.opacity(1 - stretch)
                photo.frame(width: space.size.width, height: space.size.height, alignment: .topLeading).mask { shape }
                shape.stroke(Color.highlight, lineWidth: 3).opacity(1 - stretch)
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
