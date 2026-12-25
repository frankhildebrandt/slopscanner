import Foundation
import Testing
@testable import Slopscanner

struct SharedFolderTests {
    private let folder = SharedFolder(root: .temporaryDirectory.appending(path: UUID().uuidString))

    private func share(_ names: String...) throws {
        let share = URL.temporaryDirectory.appending(path: UUID().uuidString)
        try FileManager.default.createDirectory(at: share, withIntermediateDirectories: true)
        for name in names { try Data(name.utf8).write(to: share.appending(path: name)) }
        try folder.add(share)
    }

    @Test func nothingIsThereBeforeTheFirstShare() {
        #expect(folder.shares.isEmpty)
    }

    @Test func everyShareStaysTogetherAndTheOldestComesFirst() throws {
        try share("00001.pdf", "00000.jpg")
        try share("00000.png")
        let names = try folder.shares.map { try $0.sortedFiles().map(\.lastPathComponent) }
        #expect(names == [["00000.jpg", "00001.pdf"], ["00000.png"]])
    }

    @Test func aShareThatIsTakenOutIsNotImportedAgain() throws {
        try share("00000.jpg")
        let taken = try #require(folder.shares.first).movedToNewPhotos()
        #expect(folder.shares.isEmpty)
        #expect(try taken.sortedFiles().count == 1)
    }

    @Test func theFilesStayOutOfTheBackup() throws {
        try share("00000.jpg")
        #expect(try folder.root.resourceValues(forKeys: [.isExcludedFromBackupKey]).isExcludedFromBackup == true)
    }
}
