import Foundation

extension URL {
    /// Photos that are on their way into the app. They are kept until its next start, because undoing needs them.
    private static let newPhotos = temporaryDirectory.appending(path: "photos", directoryHint: .isDirectory)

    /// Where iOS puts copies of the files that other apps pass on. It never deletes them and adds them to the backup.
    static let inbox = documentsDirectory.appending(path: "Inbox", directoryHint: .isDirectory)

    static func newPhoto(type: String) -> URL {
        try? FileManager.default.createDirectory(at: newPhotos, withIntermediateDirectories: true)
        return newPhotos.appending(path: UUID().uuidString).appendingPathExtension(type)
    }

    static func deleteOldPhotos() {
        try? FileManager.default.removeItem(at: newPhotos)
    }

    /// Has to wait until files that were just passed on have been taken out, which is not yet the case when the app starts.
    static func emptyInbox() {
        try? FileManager.default.removeItem(at: inbox)
    }

    /// The files in this folder by their names.
    func sortedFiles() throws -> [URL] {
        try FileManager.default.contentsOfDirectory(at: self, includingPropertiesForKeys: nil)
            .sorted { $0.lastPathComponent < $1.lastPathComponent }
    }

    /// Takes a file or a folder that another app has passed on, so that it is deleted like any other new photo.
    func movedToNewPhotos() throws -> URL {
        let photo = URL.newPhoto(type: pathExtension)
        try FileManager.default.moveItem(at: self, to: photo)
        return photo
    }
}
