import Testing
import UIKit
import UniformTypeIdentifiers

struct AttachmentsTests {
    private let picture = UIGraphicsImageRenderer(size: CGSize(width: 20, height: 30)).image { _ in }

    private func provider(_ type: UTType, _ data: Data?) -> NSItemProvider {
        let provider = NSItemProvider()
        provider.registerDataRepresentation(for: type, visibility: .all) { completion in
            completion(data, data == nil ? CocoaError(.fileReadUnknown) : nil)
            return nil
        }
        return provider
    }

    @Test func theFilesKeepTheirOrderAndTheirType() async throws {
        let folder = try await [provider(.pdf, Data("pdf".utf8)), provider(.png, Data("png".utf8))].saved()
        #expect(try Data(contentsOf: folder.appending(path: "00000.pdf")) == Data("pdf".utf8))
        #expect(try Data(contentsOf: folder.appending(path: "00001.png")) == Data("png".utf8))
    }

    @Test func aFileThatCannotBeLoadedKeepsItsPlace() async throws {
        let folder = try await [provider(.pdf, nil), provider(.png, Data("png".utf8))].saved()
        #expect(try FileManager.default.contentsOfDirectory(atPath: folder.path(percentEncoded: false)).sorted() == ["00000", "00001.png"])
    }

    /// Some apps pass on an image that was never a file.
    @Test(arguments: [true, false])
    func anImageInMemoryBecomesAFile(isTyped: Bool) async throws {
        let provider = isTyped ? NSItemProvider(item: picture, typeIdentifier: UTType.image.identifier) : NSItemProvider(object: picture)
        let folder = try await [provider].saved()
        let file = try #require(try FileManager.default.contentsOfDirectory(at: folder, includingPropertiesForKeys: nil).first)
        #expect(UIImage(data: try Data(contentsOf: file)) != nil)
    }
}
