import ScannerCore
import SwiftUI

/// The map with the line, or with the route once it has been found, and the taps. Everything keeps its size if the map is
/// enlarged. The colors do not depend on the theme, because a map does not either. Hardly any uses them for its trails.
struct RoutePhoto: View {
    static let routeColor = Color(red: 0.04, green: 0.3, blue: 1)
    static let gapColor = Color(red: 0.84, green: 0, blue: 0.6)
    private static let padding: CGFloat = 16

    let image: UIImage
    let state: RouteState
    let onTap: (CGPoint) -> Void
    @State private var zoom: CGFloat = 1
    @State private var size = CGSize.zero

    var body: some View {
        ZoomView(onTap: tap, onZoom: { zoom = $0 }) {
            Image(uiImage: image)
                .resizable()
                .scaledToFit()
                .accessibilityLabel(Text(.tabPhoto))
                .overlay { Canvas { context, size in draw(in: context, size: size) } }
                .padding(Self.padding)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .onGeometryChange(for: CGSize.self) { $0.size } action: { size = $0 }
        .background(Color.containerHigh)
        .clipped()
    }

    /// Passes the place on in shares of the photo, unless it is next to it.
    private func tap(_ place: CGPoint) {
        let inside = CGSize(width: size.width - 2 * Self.padding, height: size.height - 2 * Self.padding)
        let photo = inside.frame(fitting: image.size).offsetBy(dx: Self.padding, dy: Self.padding)
        if photo.contains(place) { onTap(CGPoint(x: (place.x - photo.minX) / photo.width, y: (place.y - photo.minY) / photo.height)) }
    }

    private func draw(in context: GraphicsContext, size: CGSize) {
        if let route = state.route {
            for part in route.parts { draw(part.line, isKnown: part.isOnTrail, in: context, size: size) }
        } else {
            draw(state.line, isKnown: true, in: context, size: size)
        }
        for tap in state.taps {
            let place = CGPoint(tap, in: size)
            context.fill(circle(at: place, radius: 7.5 / zoom), with: .color(.white))
            context.fill(circle(at: place, radius: 6 / zoom), with: .color(Self.routeColor))
        }
    }

    private func draw(_ line: [ScannerCore.recognition.Corner], isKnown: Bool, in context: GraphicsContext, size: CGSize) {
        let path = Path { $0.addLines(line.map { CGPoint($0, in: size) }) }
        func style(_ width: CGFloat, dash: [CGFloat] = []) -> StrokeStyle {
            StrokeStyle(lineWidth: width / zoom, lineCap: .round, lineJoin: .round, dash: dash.map { $0 / zoom })
        }
        context.stroke(path, with: .color(.white.opacity(0.7)), style: style(6))
        context.stroke(path, with: .color(isKnown ? Self.routeColor : Self.gapColor), style: style(3, dash: isKnown ? [] : [6, 6]))
    }

    private func circle(at place: CGPoint, radius: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: place.x - radius, y: place.y - radius, width: 2 * radius, height: 2 * radius))
    }
}

private extension CGPoint {
    init(_ share: ScannerCore.recognition.Corner, in size: CGSize) {
        self.init(x: share.x * size.width, y: share.y * size.height)
    }
}
