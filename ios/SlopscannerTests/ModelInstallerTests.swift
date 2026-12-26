import Foundation
import Testing
@testable import Slopscanner

struct ModelInstallerTests {
    private let expected = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

    /// The tasks stay suspended. No network or real model is needed.
    @Test func aCancelledDownloadCannotAffectItsReplacement() throws {
        let fixture = try Fixture()
        let old = fixture.task()
        let next = fixture.task()
        var transfer = ModelTransfer(defaults: fixture.defaults)
        transfer.start(old)
        transfer.cancel()
        transfer = ModelTransfer(defaults: fixture.defaults)
        #expect(!transfer.accepts(old))
        transfer.start(next)
        transfer = ModelTransfer(defaults: fixture.defaults)
        #expect(!transfer.accepts(old))
        #expect(!transfer.finish(old))
        #expect(transfer.accepts(next))
        #expect(transfer.finish(next))
        #expect(!transfer.accepts(next))
        #expect(!transfer.finish(next))
    }

    @Test func anOlderVersionMayHaveStartedADownloadWithoutSavingItsIdentifier() throws {
        let fixture = try Fixture()
        let task = fixture.task()
        let transfer = ModelTransfer(defaults: fixture.defaults)
        #expect(transfer.finish(task))
        #expect(!transfer.accepts(task))
    }

    @Test(arguments: [200, 206])
    func aDownloadIsRecoverableAsSoonAsTheDelegateReturns(status: Int) throws {
        let fixture = try Fixture()
        let old = fixture.task()
        let next = fixture.task()
        var transfer = ModelTransfer(defaults: fixture.defaults)
        transfer.start(old)
        transfer.cancel()
        transfer.start(next)
        transfer = ModelTransfer(defaults: fixture.defaults)
        let stale = try fixture.download("stale")
        #expect(try !transfer.keep(stale, from: old, status: 200, in: fixture.files))
        let completed = try fixture.download("abc")
        #expect(try transfer.keep(completed, from: next, status: status, in: fixture.files))
        #expect(!FileManager.default.fileExists(atPath: completed.path))
        #expect(!FileManager.default.fileExists(atPath: fixture.files.model.path))

        // Simulate a relaunch before verification. A late callback must leave the saved bytes alone.
        transfer = ModelTransfer(defaults: fixture.defaults)
        let restored = ModelFiles(model: fixture.files.model)
        #expect(try !transfer.keep(stale, from: old, status: 200, in: restored))
        #expect(try !transfer.keep(stale, from: next, status: 200, in: restored))
        #expect(restored.install(expectedHash: expected))
        #expect(try Data(contentsOf: restored.model) == Data("abc".utf8))
    }

    @Test func anErrorResponseIsNeverSavedForVerification() throws {
        let fixture = try Fixture()
        let transfer = ModelTransfer(defaults: fixture.defaults)
        let task = fixture.task()
        transfer.start(task)
        let response = try fixture.download("not found")
        #expect(throws: URLError.self) {
            try transfer.keep(response, from: task, status: 404, in: fixture.files)
        }
        #expect(!FileManager.default.fileExists(atPath: fixture.files.partial.path))
        #expect(!transfer.accepts(task))
    }

    @Test func aDuplicateDeliveryCannotReplaceAFileAwaitingVerification() throws {
        let fixture = try Fixture()
        let transfer = ModelTransfer(defaults: fixture.defaults)
        let task = fixture.task()
        transfer.start(task)
        try Data("abc".utf8).write(to: fixture.files.partial)
        let duplicate = try fixture.download("duplicate")
        #expect(throws: CocoaError.self) {
            try transfer.keep(duplicate, from: task, status: 200, in: fixture.files)
        }
        #expect(fixture.files.install(expectedHash: expected))
    }

    @Test func aMissingOrDamagedFileCanBeReplacedByTheVerifiedDownload() throws {
        let fixture = try Fixture()
        let files = fixture.files
        #expect(!files.install(expectedHash: expected))
        try Data("ab".utf8).write(to: files.partial)
        #expect(!files.install(expectedHash: expected))
        #expect(!FileManager.default.fileExists(atPath: files.model.path))
        #expect(!FileManager.default.fileExists(atPath: files.partial.path))
        try Data("abc".utf8).write(to: files.partial)
        #expect(files.install(expectedHash: expected))
        #expect(!FileManager.default.fileExists(atPath: files.partial.path))
        #expect(try Data(contentsOf: files.model) == Data("abc".utf8))
    }

    private final class Fixture {
        let session = URLSession(configuration: .ephemeral)
        let directory: URL
        let defaults: UserDefaults
        let files: ModelFiles

        init() throws {
            let id = UUID().uuidString
            directory = URL.temporaryDirectory.appending(path: id)
            defaults = UserDefaults(suiteName: id)!
            files = ModelFiles(model: directory.appending(path: "model.litertlm"))
            try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        }

        deinit {
            session.invalidateAndCancel()
            defaults.removePersistentDomain(forName: directory.lastPathComponent)
            try? FileManager.default.removeItem(at: directory)
        }

        func task() -> URLSessionDownloadTask {
            session.downloadTask(with: URL(string: "https://example.invalid/model")!)
        }

        func download(_ text: String) throws -> URL {
            let file = directory.appending(path: UUID().uuidString)
            try Data(text.utf8).write(to: file)
            return file
        }
    }
}
