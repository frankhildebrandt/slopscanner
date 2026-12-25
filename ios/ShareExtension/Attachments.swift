import UIKit
import UniformTypeIdentifiers

extension [NSItemProvider] {
    /// Copies the files into a new folder. Their names keep the order in which they were shared.
    func saved() async throws -> URL {
        let folder = URL.temporaryDirectory.appending(path: UUID().uuidString, directoryHint: .isDirectory)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        for (index, attachment) in enumerated() {
            try await attachment.save(in: folder, name: String(format: "%05d", index))
        }
        return folder
    }
}

private extension NSItemProvider {
    /// A file that cannot be loaded leaves an empty one, so that the import fails instead of leaving out a page in silence.
    func save(in folder: URL, name: String) async throws {
        let file = folder.appending(path: name)
        if let image = await imageInMemory()?.jpegData(compressionQuality: 1) {
            return try image.write(to: file.appendingPathExtension(for: .jpeg))
        }
        guard let type = registeredContentTypes.first(where: { $0.conforms(to: .pdf) || $0.conforms(to: .image) }),
              (try? await copy(type, to: file.appendingPathExtension(for: type))) != nil
        else { return try Data().write(to: file) }
    }

    /// Some apps pass on an image that was never a file. It has no more than the general type.
    private func imageInMemory() async -> UIImage? {
        guard registeredContentTypes.contains(.image) else { return nil }
        return try? await loadItem(forTypeIdentifier: UTType.image.identifier) as? UIImage
    }

    /// The other app only lends the file until the handler returns.
    private func copy(_ type: UTType, to copy: URL) async throws {
        try await withCheckedThrowingContinuation { continuation in
            _ = loadFileRepresentation(for: type) { file, _, error in
                continuation.resume(with: Result {
                    guard let file else { throw error ?? CocoaError(.fileReadUnknown) }
                    try FileManager.default.copyItem(at: file, to: copy)
                })
            }
        }
    }
}
