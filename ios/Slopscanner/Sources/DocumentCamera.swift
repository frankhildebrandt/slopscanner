import SwiftUI
import VisionKit

/// The document scanner of the system, which takes any number of pages, cuts them out and straightens them.
struct DocumentCamera: UIViewControllerRepresentable {
    /// Gets the files of all pages, or none if the user has changed their mind.
    let onEnd: ([URL]) -> Void

    func makeUIViewController(context: Context) -> VNDocumentCameraViewController {
        let camera = VNDocumentCameraViewController()
        camera.delegate = context.coordinator
        return camera
    }

    func updateUIViewController(_ camera: VNDocumentCameraViewController, context: Context) {}

    func makeCoordinator() -> Coordinator { Coordinator(onEnd: onEnd) }

    final class Coordinator: NSObject, VNDocumentCameraViewControllerDelegate {
        private let onEnd: ([URL]) -> Void

        init(onEnd: @escaping ([URL]) -> Void) {
            self.onEnd = onEnd
        }

        func documentCameraViewController(_ camera: VNDocumentCameraViewController, didFinishWith scan: VNDocumentCameraScan) {
            onEnd((0..<scan.pageCount).map { scan.imageOfPage(at: $0).savedToCache() })
        }

        func documentCameraViewControllerDidCancel(_ camera: VNDocumentCameraViewController) {
            onEnd([])
        }

        func documentCameraViewController(_ camera: VNDocumentCameraViewController, didFailWithError error: any Error) {
            onEnd([])
        }
    }
}

private extension UIImage {
    /// If there is no space left, the import does not find the file and tells the user.
    func savedToCache() -> URL {
        let file = URL.newPhoto(type: "jpg")
        try? jpegData(compressionQuality: 0.95)?.write(to: file)
        return file
    }
}
