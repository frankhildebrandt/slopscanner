import SwiftUI
import VisionKit

/// Where new pages come from.
enum PageSource {
    case camera
    case photos

    /// The simulator has no camera.
    static var isCameraAvailable: Bool { VNDocumentCameraViewController.isSupported }
}

extension View {
    /// Opens the source that has been chosen and hands over what the user picked there.
    func pageSource(_ source: Binding<PageSource?>, onPages: @escaping (NewPages) -> Void) -> some View {
        modifier(PageSourcePicker(source: source, onPages: onPages))
    }
}

private struct PageSourcePicker: ViewModifier {
    @Binding var source: PageSource?
    let onPages: (NewPages) -> Void

    func body(content: Content) -> some View {
        content
            .fullScreenCover(isPresented: isOpen(.camera)) {
                DocumentCamera { source = nil; if !$0.isEmpty { onPages(NewPages(photos: $0, isCropped: true)) } }
                    .ignoresSafeArea()
            }
            .photoPicker(isPresented: isOpen(.photos)) { onPages(NewPages(photos: $0, isCropped: false)) }
    }

    private func isOpen(_ choice: PageSource) -> Binding<Bool> {
        Binding { source == choice } set: { if !$0, source == choice { source = nil } }
    }
}

/// The entries of a menu that asks where new pages come from.
struct PageSourceButtons: View {
    @Binding var source: PageSource?

    var body: some View {
        Button(.scan, systemImage: "document.viewfinder") { source = .camera }.disabled(!PageSource.isCameraAvailable)
        Button(.pickPhoto, systemImage: "photo.on.rectangle") { source = .photos }
    }
}
