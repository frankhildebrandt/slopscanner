import Foundation
import ScannerCore
import UIKit

/// Holds the objects that live as long as the app.
@MainActor
final class Services {
    let installer: ModelInstaller
    let scanner: Scanner
    private let transcriber: GemmaTranscriber

    init() {
        let files = URL.applicationSupportDirectory
        try? files.prepareForScans()
        let cache = URL.cachesDirectory.path(percentEncoded: false)
        installer = ModelInstaller(folder: files)
        transcriber = GemmaTranscriber(modelFile: installer.modelFile, cache: cache)
        scanner = ScannerCore.session.createScanner(
            files: files.path(percentEncoded: false),
            cache: cache,
            fonts: Bundle.main.bundleURL.appending(path: "fonts").path(percentEncoded: false),
            transcriber: transcriber,
            notifier: StayNotifier()
        )
        scanner.followStays()
    }

    /// Forgets the reminders of stays that have ended since the app was used last.
    func refreshReminders() {
        Task { [scanner] in try? await scanner.stayReminders.refresh() }
    }

    /// The language model takes a lot of memory, so it is only kept while the app is visible.
    func freeMemory() {
        transcriber.unload()
    }
}

private extension URL {
    /// The scans never leave the device, not even in a backup.
    func prepareForScans() throws {
        try FileManager.default.createDirectory(at: self, withIntermediateDirectories: true)
        var folder = self
        var values = URLResourceValues()
        values.isExcludedFromBackup = true
        try folder.setResourceValues(values)
    }
}
