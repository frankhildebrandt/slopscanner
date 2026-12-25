import AVFoundation
import SwiftUI

/// The picture of the camera with the outline of the page. It fills the whole screen and gets dark while a photo is taken.
struct Viewfinder: View {
    let model: CaptureModel

    var body: some View {
        CameraPreview(session: model.camera.session)
            .overlay { if let page = model.guidance?.corners { PageOutline(corners: page.corners.map { CGPoint(x: $0.x, y: $0.y) }, isGood: isGood) } }
            .overlay { Color.black.opacity(model.isTaking ? 0.6 : 0).animation(.default, value: model.isTaking) }
            .onGeometryChange(for: CGSize.self, of: \.size) { model.camera.fill($0) }
            .ignoresSafeArea()
    }

    private var isGood: Bool { model.hint == .HOLD_STILL || model.hint == .NEXT_PAGE }
}

/// The `corners` are shares of the width and the height.
private struct PageOutline: View {
    let corners: [CGPoint]
    let isGood: Bool

    var body: some View {
        GeometryReader { space in
            Path {
                $0.addLines(corners.map { CGPoint(x: $0.x * space.size.width, y: $0.y * space.size.height) })
                $0.closeSubpath()
            }
            .stroke(isGood ? Color.accentColor : .highlight, style: StrokeStyle(lineWidth: 3, lineJoin: .round))
        }
    }
}

private struct CameraPreview: UIViewRepresentable {
    let session: AVCaptureSession

    func makeUIView(context: Context) -> PreviewView {
        let view = PreviewView()
        view.preview.session = session
        view.preview.videoGravity = .resizeAspectFill
        return view
    }

    func updateUIView(_ view: PreviewView, context: Context) {}

    final class PreviewView: UIView {
        override static var layerClass: AnyClass { AVCaptureVideoPreviewLayer.self }

        var preview: AVCaptureVideoPreviewLayer { layer as! AVCaptureVideoPreviewLayer }
    }
}
