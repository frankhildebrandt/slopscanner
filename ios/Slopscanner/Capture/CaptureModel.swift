import Foundation

/// Takes photos of pages until the user is done.
@MainActor @Observable
final class CaptureModel {
    private(set) var photos: [URL] = []

    /// Nil until the camera has seen something.
    private(set) var guidance: Guidance?
    private(set) var isTaking = false
    private(set) var hasFailed = false
    var hint: CaptureHint? { isTaking ? .HOLD_STILL : guidance?.hint }
    var mode = CaptureMode.saved { didSet { mode.save() } }
    let camera = PageCamera()
    private let watcher = PageWatcher()

    /// What the user wants, or nil if that is up to the assistant.
    private var chosenLamp: Bool?

    var isLampOn: Bool { chosenLamp ?? guidance?.needsLamp ?? false }

    /// Runs until the screen is closed.
    func run() async {
        camera.start()
        defer { camera.stop() }
        for await view in camera.views where !isTaking {
            let next = await watcher.follow(view, mode: mode)
            guidance = next
            camera.turnLamp(isLampOn)
            if next.takesPhoto, !isTaking { savePhoto() }
        }
    }

    func toggleLamp() {
        chosenLamp = !isLampOn
    }

    /// For the button. The page in sight is not taken once more on its own.
    func takePhoto() {
        guard !isTaking else { return }
        Task { await watcher.photoTaken() }
        savePhoto()
    }

    func discardLastPhoto() {
        guard let last = photos.popLast() else { return }
        try? FileManager.default.removeItem(at: last)
        Task { await watcher.photoDiscarded() }
    }

    private func savePhoto() {
        isTaking = true
        hasFailed = false
        Task {
            do { photos.append(try await camera.takePhoto()) } catch { hasFailed = true }
            isTaking = false
        }
    }
}

/// Keeps the guide off the main thread and away from two callers at once.
private actor PageWatcher {
    private let guide = CaptureGuide()

    func follow(_ view: CameraView, mode: CaptureMode) -> Guidance { guide.follow(view: view, mode: mode) }

    func photoTaken() { guide.photoTaken() }

    func photoDiscarded() { guide.photoDiscarded() }
}

private extension CaptureMode {
    private static let key = "captureMode"

    /// What the user has chosen the last time.
    static var saved: CaptureMode {
        UserDefaults.standard.string(forKey: key).flatMap { CaptureMode($0) } ?? .AUTO
    }

    func save() {
        UserDefaults.standard.set(description, forKey: Self.key)
    }
}
