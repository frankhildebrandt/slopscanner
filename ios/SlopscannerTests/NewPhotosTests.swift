import Foundation
import Testing
@testable import Slopscanner

/// All tests share the folders of the app.
@Suite(.serialized)
struct NewPhotosTests {
    private let files = FileManager.default

    private func passOn(_ name: String) throws -> URL {
        try files.createDirectory(at: .inbox, withIntermediateDirectories: true)
        let file = URL.inbox.appending(path: name)
        try Data(name.utf8).write(to: file)
        return file
    }

    @Test func aFileFromAnotherAppLeavesTheInbox() throws {
        let file = try passOn("invoice.pdf")
        let photo = try file.movedToNewPhotos()
        #expect(!files.fileExists(atPath: file.path(percentEncoded: false)))
        #expect(photo.pathExtension == "pdf")
        #expect(try Data(contentsOf: photo) == Data("invoice.pdf".utf8))
    }

    @Test func aFileThatIsTakenOutIsGoneAfterTheNextStart() throws {
        let photo = try passOn("invoice.pdf").movedToNewPhotos()
        URL.deleteOldPhotos()
        #expect(!files.fileExists(atPath: photo.path(percentEncoded: false)))
    }

    @Test func whatWasNeverImportedIsDeleted() throws {
        let file = try passOn("ignored.jpg")
        URL.emptyInbox()
        #expect(!files.fileExists(atPath: file.path(percentEncoded: false)))
    }
}
