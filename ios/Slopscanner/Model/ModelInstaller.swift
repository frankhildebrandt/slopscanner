import CryptoKit
import Foundation
import Network
import Observation
import ScannerCore

/// Downloads the language model once. The system continues the transfer when the app is closed.
@MainActor
@Observable
final class ModelInstaller {
    nonisolated static let sessionId = "io.hildebrandt.slopscanner.model"

    private(set) var state = ModelState.missing
    private let files: ModelFiles
    var modelFile: URL { files.model }

    @ObservationIgnored private var session: URLSession!
    @ObservationIgnored private let transfer = ModelTransfer()
    @ObservationIgnored private var restoring = false
    @ObservationIgnored private var startWhenRestored = false
    @ObservationIgnored private let network = NWPathMonitor(prohibitedInterfaceTypes: [.cellular])
    @ObservationIgnored fileprivate var backgroundEvents = AsyncStream<Void>.makeStream()

    init(folder: URL) {
        files = ModelFiles(model: folder.appending(path: ScannerCore.recognition.MODEL_FILE_NAME))
        // The delegate must check the current task and keep the file before returning, in order with start and cancel.
        session = URLSession(configuration: .wifiOnly, delegate: DownloadDelegate(installer: self), delegateQueue: .main)
        if FileManager.default.fileExists(atPath: modelFile.path) {
            transfer.reset()
            state = .ready
            return
        }
        network.pathUpdateHandler = { [weak self] _ in
            Task { @MainActor in self?.updateNetwork() }
        }
        network.start(queue: .main)
        if FileManager.default.fileExists(atPath: files.partial.path) {
            // iOS may have suspended the app while it was verifying the completed transfer.
            transfer.reset()
            verify()
        } else {
            restoring = true
            Task { await resume() }
        }
    }

    func start() {
        guard state == .missing || state == .failed else { return }
        if restoring {
            startWhenRestored = true
            return
        }
        let task = session.downloadTask(with: URL(string: ScannerCore.recognition.MODEL_URL)!)
        transfer.start(task)
        state = .downloading(progress: 0, isWaiting: isOffline)
        task.resume()
    }

    func cancel() {
        guard case .downloading = state else { return }
        startWhenRestored = false
        transfer.cancel()
        state = .missing
    }

    /// The delegate can also report progress or completion before this query returns.
    private func resume() async {
        let tasks = await session.allTasks
        restoring = false
        if let task = tasks.first(where: { $0.state == .running && transfer.accepts($0) }) {
            showProgress(of: task, received: task.countOfBytesReceived, total: task.countOfBytesExpectedToReceive)
        } else if startWhenRestored {
            start()
        }
    }

    /// The delegate can finish before SwiftUI asks us to handle a background wake-up.
    func waitForBackgroundEvents() async {
        var events = backgroundEvents.stream.makeAsyncIterator()
        // Cancellation ends the stream. A later wake-up needs its own one.
        if await events.next() == nil { backgroundEvents = AsyncStream<Void>.makeStream() }
    }

    fileprivate func showProgress(of task: URLSessionTask, received: Int64, total: Int64) {
        guard transfer.accepts(task) else { return }
        let share = ScannerCore.recognition.modelProgress(received: received, total: total)
        state = .downloading(progress: share, isWaiting: isOffline)
    }

    fileprivate func install(_ file: URL, from task: URLSessionTask) {
        let status = (task.response as? HTTPURLResponse)?.statusCode
        do {
            if try transfer.keep(file, from: task, status: status, in: files) { verify() }
        } catch {
            state = .failed
        }
    }

    private func verify() {
        state = .verifying
        let hash = ScannerCore.recognition.MODEL_SHA256
        Task {
            let installed = await Task.detached { [files] in files.install(expectedHash: hash) }.value
            state = installed ? .ready : .failed
        }
    }

    fileprivate func fail(_ task: URLSessionTask) {
        if transfer.finish(task) { state = .failed }
    }

    private var isOffline: Bool { network.currentPath.status != .satisfied || network.currentPath.isExpensive }

    private func updateNetwork() {
        guard case let .downloading(progress, _) = state else { return }
        state = .downloading(progress: progress, isWaiting: isOffline)
    }
}

/// A cancelled task can still send callbacks, even when iOS relaunches the app to deliver them.
final class ModelTransfer {
    private static let key = "modelDownloadTask"
    private let defaults: UserDefaults
    private var task: URLSessionTask?

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    func start(_ task: URLSessionTask) {
        self.task = task
        defaults.set(task.taskIdentifier, forKey: Self.key)
    }

    func accepts(_ task: URLSessionTask) -> Bool {
        if let current = self.task { return current.taskIdentifier == task.taskIdentifier }
        // Only older versions started downloads without recording the identifier.
        let expected = defaults.object(forKey: Self.key) as? Int
        guard expected == nil || expected == task.taskIdentifier else { return false }
        self.task = task
        return true
    }

    /// A resumed download can finish with HTTP 206. The system removes the temporary file after this callback.
    func keep(_ file: URL, from task: URLSessionTask, status: Int?, in files: ModelFiles) throws -> Bool {
        guard accepts(task) else { return false }
        defer { reset() }
        guard status == 200 || status == 206 else { throw URLError(.badServerResponse) }
        try FileManager.default.moveItem(at: file, to: files.partial)
        return true
    }

    func finish(_ task: URLSessionTask) -> Bool {
        guard accepts(task) else { return false }
        reset()
        return true
    }

    func cancel() {
        task?.cancel()
        reset()
    }

    func reset() {
        task = nil
        defaults.set(NSNotFound, forKey: Self.key)
    }
}

/// The file only gets its final name after every byte has been checked.
struct ModelFiles {
    let model: URL
    var partial: URL { model.appendingPathExtension("part") }

    func install(expectedHash: String) -> Bool {
        do {
            guard try partial.sha256() == expectedHash else { throw CocoaError(.fileReadCorruptFile) }
            try FileManager.default.moveItem(at: partial, to: model)
            return true
        } catch {
            try? FileManager.default.removeItem(at: partial)
            return false
        }
    }
}

private extension URLSessionConfiguration {
    static var wifiOnly: URLSessionConfiguration {
        let configuration = URLSessionConfiguration.background(withIdentifier: ModelInstaller.sessionId)
        configuration.allowsCellularAccess = false
        configuration.allowsExpensiveNetworkAccess = false
        return configuration
    }
}

/// The session delivers all delegate calls on the main queue.
@MainActor
private final class DownloadDelegate: NSObject, @preconcurrency URLSessionDownloadDelegate {
    private weak let installer: ModelInstaller?

    init(installer: ModelInstaller) {
        self.installer = installer
    }

    func urlSession(
        _ session: URLSession, downloadTask: URLSessionDownloadTask,
        didWriteData bytes: Int64, totalBytesWritten written: Int64, totalBytesExpectedToWrite total: Int64
    ) {
        installer?.showProgress(of: downloadTask, received: written, total: total)
    }

    func urlSession(_ session: URLSession, downloadTask: URLSessionDownloadTask, didFinishDownloadingTo location: URL) {
        installer?.install(location, from: downloadTask)
    }

    func urlSession(_ session: URLSession, task: URLSessionTask, didCompleteWithError error: (any Error)?) {
        guard error != nil else { return }
        installer?.fail(task)
    }

    func urlSessionDidFinishEvents(forBackgroundURLSession session: URLSession) {
        installer?.backgroundEvents.continuation.yield(())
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
