import PhotosUI
import SwiftUI

extension View {
    /// Lets the user pick the pages of a document in their order.
    func photoPicker(isPresented: Binding<Bool>, onPhotos: @escaping ([URL]) -> Void) -> some View {
        modifier(PhotoPicker(isPresented: isPresented, onPhotos: onPhotos))
    }
}

private struct PhotoPicker: ViewModifier {
    @Binding var isPresented: Bool
    let onPhotos: ([URL]) -> Void
    @State private var selection: [PhotosPickerItem] = []

    func body(content: Content) -> some View {
        content
            .photosPicker(isPresented: $isPresented, selection: $selection, selectionBehavior: .ordered, matching: .images)
            .onChange(of: selection) { _, items in
                guard !items.isEmpty else { return }
                selection = []
                Task { await load(items) }
            }
    }

    /// A photo that cannot be loaded keeps its place, so that the import fails instead of leaving out a page in silence.
    private func load(_ items: [PhotosPickerItem]) async {
        var photos: [URL] = []
        for item in items {
            let photo = try? await item.loadTransferable(type: PickedPhoto.self)
            photos.append(photo?.file ?? .newPhoto(type: "missing"))
        }
        onPhotos(photos)
    }
}

/// A copy of a photo from the library, which the app may only read for a moment.
private struct PickedPhoto: Transferable {
    let file: URL

    static var transferRepresentation: some TransferRepresentation {
        FileRepresentation(importedContentType: .image) { received in
            let copy = URL.newPhoto(type: received.file.pathExtension)
            try FileManager.default.copyItem(at: received.file, to: copy)
            return PickedPhoto(file: copy)
        }
    }
}

extension URL {
    /// Photos that are on their way into the app. They are kept until its next start, because undoing needs them.
    private static let newPhotos = temporaryDirectory.appending(path: "photos", directoryHint: .isDirectory)

    static func newPhoto(type: String) -> URL {
        try? FileManager.default.createDirectory(at: newPhotos, withIntermediateDirectories: true)
        return newPhotos.appending(path: UUID().uuidString).appendingPathExtension(type)
    }

    static func deleteOldPhotos() {
        try? FileManager.default.removeItem(at: newPhotos)
    }
}
