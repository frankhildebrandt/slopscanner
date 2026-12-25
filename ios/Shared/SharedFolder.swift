import Foundation

/// Hands files from the share extension over to the app. Each share is a folder of its own and becomes one document.
struct SharedFolder {
    /// Nil if the app is not signed for the group.
    static let group = FileManager.default
        .containerURL(forSecurityApplicationGroupIdentifier: "group.io.hildebrandt.slopscanner")
        .map { SharedFolder(root: $0.appending(path: "Shared", directoryHint: .isDirectory)) }

    /// Opens the app, which then looks into the folder.
    static let appURL = URL(string: "slopscanner://shared")!

    let root: URL

    /// Moves a complete share in at once, so that the app never sees half of it.
    func add(_ share: URL) throws {
        try prepareRoot()
        try FileManager.default.moveItem(at: share, to: root.appending(path: UUID().uuidString))
    }

    /// The shares that have not been taken out yet, oldest first.
    var shares: [URL] {
        let folders = try? FileManager.default.contentsOfDirectory(at: root, includingPropertiesForKeys: [.creationDateKey])
        return (folders ?? []).sorted { $0.creationDate < $1.creationDate }
    }

    /// The files never leave the device, not even in a backup.
    private func prepareRoot() throws {
        try FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
        var folder = root
        var values = URLResourceValues()
        values.isExcludedFromBackup = true
        try folder.setResourceValues(values)
    }
}

private extension URL {
    var creationDate: Date {
        (try? resourceValues(forKeys: [.creationDateKey]))?.creationDate ?? .distantPast
    }
}
