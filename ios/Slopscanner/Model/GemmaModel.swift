import Foundation
import LiteRTLM
import OSLog

/// A local Gemma model that understands texts and photos and writes Markdown.
actor GemmaModel {
    private static let maxTokens = 4096

    private let modelFile: URL
    private let cache: String
    private var engine: Engine?
    private var isAnswering = false

    init(modelFile: URL, cache: String) {
        self.modelFile = modelFile
        self.cache = cache
    }

    /// Returns true if the answer was too long. Everything written so far is reported again and again.
    func answer(_ prompt: String, about photo: String?, onOutput: (String) -> Void) async throws -> Bool {
        isAnswering = true
        defer { isAnswering = false }
        let engine = try await loadedEngine()
        try Task.checkCancellation()
        let contents: [Content] = (photo.map { [.imageFile($0)] } ?? []) + [.text(prompt)]
        let conversation = try await engine.createConversation(with: .exact)
        var output = ""
        var isTruncated = false
        try await withTaskCancellationHandler {
            for try await chunk in conversation.sendMessageStream(Message(contents: contents)) {
                output += chunk.toString
                isTruncated = chunk.finishReason == "max_tokens"
                onOutput(output)
            }
        } onCancel: {
            try? conversation.cancel()
        }
        return isTruncated
    }

    /// Frees the memory of the model, unless it is still needed.
    func unload() {
        if !isAnswering { engine = nil }
    }

    /// Prefers the GPU and falls back to the slower CPU where that is not possible.
    private func loadedEngine() async throws -> Engine {
        if let engine { return engine }
        let loaded: Engine
        do {
            loaded = try await load(.gpu)
        } catch {
            Logger.model.warning("GPU not usable, falling back to the CPU: \(error)")
            loaded = try await load(.cpu())
        }
        engine = loaded
        return loaded
    }

    private func load(_ backend: Backend) async throws -> Engine {
        let config = try EngineConfig(
            modelPath: modelFile.path, backend: backend, visionBackend: backend, maxNumTokens: Self.maxTokens, cacheDir: cache
        )
        let engine = Engine(engineConfig: config)
        try await engine.initialize()
        return engine
    }
}

private extension ConversationConfig {
    /// Always picks the most likely word, because neither a transcription nor a summary must be creative.
    static var exact: ConversationConfig {
        get throws { ConversationConfig(samplerConfig: try SamplerConfig(topK: 1, topP: 1.0, temperature: 0.0)) }
    }
}
