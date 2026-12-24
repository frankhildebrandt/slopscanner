import SwiftUI

/// Lets the user lay a line onto the fold of an open book, starting with a suggestion, and split it there. Asks first if
/// the text of the page has been corrected, because that will be lost.
struct SplitView: View {
    let image: UIImage
    let page: DocumentPage
    let document: OpenDocument
    let onEnd: () -> Void
    @State private var fold: Fold?
    @State private var isAsking = false

    var body: some View {
        ScrollView {
            if let fold {
                VStack(spacing: 16) {
                    Text(.splitHint).frame(maxWidth: .infinity, alignment: .leading)
                    FoldPicker(image: image, fold: fold) { self.fold = $0 }
                    HStack(spacing: 12) {
                        Button(.cancel, action: onEnd).buttonStyle(.glass)
                        Button(.splitHere) { if page.isCorrected { isAsking = true } else { split(at: fold) } }.glassButton(isProminent: true)
                    }
                }
                .padding(16)
                .alert(.splitPageTitle, isPresented: $isAsking) {
                    Button(.splitHere, role: .destructive) { split(at: fold) }
                    Button(.cancel, role: .cancel) {}
                } message: {
                    Text(.correctionsLost)
                }
            }
        }
        .task { if fold == nil { fold = try? await document.suggestFold(page: page) } }
    }

    private func split(at fold: Fold) {
        onEnd()
        document.splitPage(page: page, fold: fold)
    }
}

/// A photo with a line across it. Each end of the line can be moved along the edge of the photo.
private struct FoldPicker: View {
    /// Both pages have to be wide enough to show something.
    private static let folds: ClosedRange<Float> = 0.1...0.9
    private static let space = "photo"

    let image: UIImage
    let fold: Fold
    let onChange: (Fold) -> Void

    var body: some View {
        Image(uiImage: image)
            .resizable()
            .scaledToFit()
            .accessibilityLabel(Text(.tabPhoto))
            .overlay {
                GeometryReader { space in
                    let size = space.size
                    let top = CGPoint(x: size.width * CGFloat(fold.top), y: 0)
                    let bottom = CGPoint(x: size.width * CGFloat(fold.bottom), y: size.height)
                    Path { $0.move(to: top); $0.addLine(to: bottom) }.stroke(Color.highlight, lineWidth: 2)
                    handle(.foldTop, at: top, width: size.width, share: fold.top) { onChange(fold.copy(top: $0, bottom: fold.bottom)) }
                    handle(.foldBottom, at: bottom, width: size.width, share: fold.bottom) { onChange(fold.copy(top: fold.top, bottom: $0)) }
                }
                .coordinateSpace(name: Self.space)
            }
            .padding(.vertical, 24)
    }

    private func handle(
        _ label: LocalizedStringResource, at place: CGPoint, width: CGFloat, share: Float, onMove: @escaping (Float) -> Void
    ) -> some View {
        Circle()
            .fill(Color.highlight)
            .frame(width: 28, height: 28)
            .frame(width: 56, height: 56)
            .contentShape(.rect)
            .position(place)
            .gesture(DragGesture(minimumDistance: 0, coordinateSpace: .named(Self.space)).onChanged { onMove(Self.clamp(Float($0.location.x / width))) })
            .accessibilityLabel(Text(label))
            .accessibilityValue(Text(Double(share), format: .percent.precision(.fractionLength(0))))
            .accessibilityAdjustableAction { onMove(Self.clamp(share + ($0 == .increment ? 0.01 : -0.01))) }
    }

    private static func clamp(_ share: Float) -> Float { min(max(share, folds.lowerBound), folds.upperBound) }
}
