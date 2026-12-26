import Foundation
import KotlinRuntime
import OSLog

/// Runs the language model for the shared core.
final class GemmaTranscriber: KotlinBase, Transcriber {
    private let modelFile: URL
    private let model: GemmaModel
    private var reading: Task<Void, Never>?

    init(modelFile: URL, cache: String) {
        self.modelFile = modelFile
        model = GemmaModel(modelFile: modelFile, cache: cache)
        super.init()
    }

    var isInstalled: Bool { FileManager.default.fileExists(atPath: modelFile.path) }

    /// The model can only do one thing at a time, so an answer that was stopped has to end first.
    func start(photo: String?, prompt: String, onOutput: @escaping (String) -> Void, onEnd: @escaping (Bool?) -> Void) {
        reading = Task { [model, previous = reading] in
            await previous?.value
            do {
                onEnd(try await model.answer(prompt, about: photo, onOutput: onOutput))
            } catch {
                if !Task.isCancelled { Logger.model.error("The language model failed: \(error)") }
                onEnd(nil)
            }
        }
    }

    func stop() {
        reading?.cancel()
    }

    func unload() {
        Task { [model] in await model.unload() }
    }
}

extension Logger {
    static let model = Logger(subsystem: "io.hildebrandt.slopscanner", category: "model")
}
