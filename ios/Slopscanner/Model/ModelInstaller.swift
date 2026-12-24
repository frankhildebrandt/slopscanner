import CryptoKit
import Foundation
import Network
import Observation

/// Downloads the language model once. The system does the transfer, so it survives leaving the app and continues
/// after a lost connection.
@MainActor
@Observable
final class ModelInstaller {
    nonisolated static let sessionId = "io.hildebrandt.slopscanner.model"

    private(set) var state = ModelState.missing
    let modelFile: URL
    @ObservationIgnored private var session: URLSession!
    @ObservationIgnored private let network = NWPathMonitor(prohibitedInterfaceTypes: [.cellular])

    init(folder: URL) {
        modelFile = folder.appending(path: Gemma.fileName)
        if FileManager.default.fileExists(atPath: modelFile.path) { state = .ready }
        session = URLSession(configuration: .wifiOnly, delegate: DownloadDelegate(installer: self), delegateQueue: nil)
        Task { await resume() }
    }

    func start() {
        state = .downloading(progress: 0, isWaiting: isOffline)
        session.downloadTask(with: Gemma.url).resume()
    }

    func cancel() {
        state = .missing
        Task { await session.allTasks.forEach { $0.cancel() } }
    }

    /// Follows a download that was started before the app was closed.
    private func resume() async {
        network.start(queue: .main)
        guard state != .ready, let task = await session.allTasks.first else { return }
        showProgress(task.progress.fractionCompleted)
    }

    fileprivate func showProgress(_ share: Double) {
        state = .downloading(progress: share, isWaiting: isOffline)
    }

    /// Only a model that has arrived completely gets its final name.
    fileprivate func install(_ file: URL) async {
        state = .verifying
        let isValid = await Task.detached { (try? file.sha256()) == Gemma.sha256 }.value
        do {
            guard isValid else { throw CocoaError(.fileReadCorruptFile) }
            try FileManager.default.moveItem(at: file, to: modelFile)
            state = .ready
        } catch {
            try? FileManager.default.removeItem(at: file)
            state = .failed
        }
    }

    fileprivate func fail() {
        state = .failed
    }

    private var isOffline: Bool { network.currentPath.status != .satisfied || network.currentPath.isExpensive }
}

private enum Gemma {
    static let fileName = "gemma-4-E2B-it.litertlm"
    static let sha256 = "3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415"
    private static let revision = "c6a1202a829ddd234650c1adaebfa7215c935c8b"
    static let url = URL(string: "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/\(revision)/\(fileName)")!
}

private extension URLSessionConfiguration {
    static var wifiOnly: URLSessionConfiguration {
        let configuration = URLSessionConfiguration.background(withIdentifier: ModelInstaller.sessionId)
        configuration.allowsCellularAccess = false
        configuration.allowsExpensiveNetworkAccess = false
        return configuration
    }
}

/// Passes on what the system reports from its own threads.
private final class DownloadDelegate: NSObject, URLSessionDownloadDelegate {
    private weak let installer: ModelInstaller?

    init(installer: ModelInstaller) {
        self.installer = installer
    }

    func urlSession(
        _ session: URLSession, downloadTask: URLSessionDownloadTask,
        didWriteData bytes: Int64, totalBytesWritten written: Int64, totalBytesExpectedToWrite total: Int64
    ) {
        let share = total > 0 ? Double(written) / Double(total) : 0
        Task { @MainActor in installer?.showProgress(share) }
    }

    /// The system deletes the file as soon as this returns.
    func urlSession(_ session: URLSession, downloadTask: URLSessionDownloadTask, didFinishDownloadingTo location: URL) {
        let isFound = (downloadTask.response as? HTTPURLResponse)?.statusCode == 200
        let file = URL.temporaryDirectory.appending(path: UUID().uuidString)
        let isKept = isFound && (try? FileManager.default.moveItem(at: location, to: file)) != nil
        Task { @MainActor in
            if isKept { await installer?.install(file) } else { installer?.fail() }
        }
    }

    func urlSession(_ session: URLSession, task: URLSessionTask, didCompleteWithError error: (any Error)?) {
        guard let error, (error as? URLError)?.code != .cancelled else { return }
        Task { @MainActor in installer?.fail() }
    }
}

private extension URL {
    func sha256() throws -> String {
        let file = try FileHandle(forReadingFrom: self)
        defer { try? file.close() }
        var hash = SHA256()
        while let data = try autoreleasepool(invoking: { try file.read(upToCount: 1 << 20) }), !data.isEmpty { hash.update(data: data) }
        return hash.finalize().map { String(format: "%02x", $0) }.joined()
    }
}
