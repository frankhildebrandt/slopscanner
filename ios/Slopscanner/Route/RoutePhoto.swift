import ScannerCore
import SwiftUI

/// The map with the line, or with the route once it has been found, and the taps. Everything keeps its size if the map is
/// enlarged. The colors do not depend on the theme, because a map does not either. Hardly any uses them for its trails.
struct RoutePhoto: View {
    static let routeColor = Color(red: 0.04, green: 0.3, blue: 1)
    static let gapColor = Color(red: 0.84, green: 0, blue: 0.6)
    static let restrictionColor = Color(red: 0.77, green: 0, blue: 0.04)
    private static let anchorColor = Color(red: 0, green: 0.36, blue: 0.32)
    private static let padding: CGFloat = 16

    static func warningColor(_ info: ScannerCore.route.TrailInfo) -> Color {
        info.access == nil ? Color(red: 0.72, green: 0.31, blue: 0) : restrictionColor
    }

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
            for part in route.parts {
                if part.info.needsWarning {
                    draw(part.line, color: Self.warningColor(part.info), dashed: part.info.access != nil, in: context, size: size)
                } else {
                    draw(part.line, color: part.isOnTrail ? Self.routeColor : Self.gapColor, dashed: !part.isOnTrail, in: context, size: size)
                }
            }
        } else {
            draw(state.line, color: Self.routeColor, dashed: false, in: context, size: size)
        }
        if let draft = state.calibration {
            let anchors = draft.anchors
            for (index, anchor) in anchors.enumerated() {
                pin(index + 1, at: CGPoint(anchor.photo, in: size), color: Self.anchorColor, in: context)
            }
            if let pending = draft.pending {
                pin(Int(draft.pendingNumber), at: CGPoint(pending, in: size), color: .black, in: context)
            }
            return
        }
        for tap in state.taps {
            let place = CGPoint(tap, in: size)
            context.fill(circle(at: place, radius: 7.5 / zoom), with: .color(.white))
            context.fill(circle(at: place, radius: 6 / zoom), with: .color(Self.routeColor))
        }
        // A dash alone would be invisible where two levels of a crossing overlap.
        for gap in state.route?.gaps ?? [] {
            guard let start = gap.line.first else { continue }
            let ring = circle(at: CGPoint(start, in: size), radius: 10 / zoom)
            context.stroke(ring, with: .color(.white), lineWidth: 6 / zoom)
            context.stroke(ring, with: .color(Self.gapColor), lineWidth: 3 / zoom)
        }
        for section in state.route?.report.sections ?? [] {
            guard let start = section.start else { continue }
            let place = CGPoint(start, in: size)
            let offset: CGFloat = section.isPoint ? (place.x < size.width / 2 ? 28 : -28) : 0
            pin(Int(section.number), at: place, color: Self.warningColor(section.info), in: context, offset: offset)
        }
    }

    private func draw(_ line: [ScannerCore.recognition.Corner], color: Color, dashed: Bool, in context: GraphicsContext, size: CGSize) {
        let path = Path { $0.addLines(line.map { CGPoint($0, in: size) }) }
        func style(_ width: CGFloat, dash: [CGFloat] = []) -> StrokeStyle {
            StrokeStyle(lineWidth: width / zoom, lineCap: .round, lineJoin: .round, dash: dash.map { $0 / zoom })
        }
        context.stroke(path, with: .color(.white.opacity(0.7)), style: style(6))
        context.stroke(path, with: .color(color), style: style(3, dash: dashed ? [6, 6] : []))
    }

    private func pin(_ number: Int, at place: CGPoint, color: Color, in context: GraphicsContext, offset: CGFloat = 0) {
        var pin = context
        pin.translateBy(x: place.x, y: place.y)
        pin.scaleBy(x: 1 / zoom, y: 1 / zoom)
        if offset != 0 {
            // Leave room for a numbered section beginning right at a gate.
            let connector = Path { $0.addLines([.zero, CGPoint(x: offset, y: 0)]) }
            pin.stroke(connector, with: .color(.white), lineWidth: 5)
            pin.stroke(connector, with: .color(color), lineWidth: 2)
            pin.translateBy(x: offset, y: 0)
        }
        let label = pin.resolve(Text(verbatim: String(number)).font(.system(size: 13, weight: .bold, design: .rounded)).foregroundColor(.white))
        let radius = max(11, label.measure(in: .init(width: 100, height: 24)).width / 2 + 4)
        pin.fill(circle(at: .zero, radius: radius + 2), with: .color(.white))
        pin.fill(circle(at: .zero, radius: radius), with: .color(color))
        pin.draw(label, at: .zero)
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
