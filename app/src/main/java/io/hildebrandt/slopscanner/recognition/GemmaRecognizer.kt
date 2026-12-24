package io.hildebrandt.slopscanner.recognition

import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.LiteRtLmJniException
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.Path

private const val LOG_TAG = "Slopscanner"

/** Recognizes print and handwriting with a local Gemma model that writes Markdown itself. */
class GemmaRecognizer(private val modelFile: File, private val cacheDir: File) : LanguageModel {
    private val mutex = Mutex()
    private var engine: Engine? = null

    override val isInstalled: Boolean get() = modelFile.exists()

    override fun recognize(photo: Path): Flow<Recognition> = flow {
        mutex.withLock {
            val engine = engine ?: loadEngine().also { engine = it }
            engine.createConversation(conversationConfig).use { conversation ->
                val output = StringBuilder()
                conversation.transcribe(photo).collect { message ->
                    output.append(message)
                    emit(Recognition(cleanModelOutput(output.toString()), message.finishReason == "max_tokens"))
                }
            }
        }
    }.onCompletion { cause ->
        if (cause != null && cause !is CancellationException) Log.e(LOG_TAG, "Accurate reading failed", cause)
    }.flowOn(Dispatchers.IO)

    /** Frees the model memory once a running recognition has ended. */
    suspend fun close() = mutex.withLock {
        engine?.close()
        engine = null
    }

    /**
     * Streams the answer of the model. The library drops messages when its channel is full and keeps
     * generating after the collector is gone, so the channel is unlimited and a stop is passed on.
     */
    private fun Conversation.transcribe(photo: Path) =
        sendMessageStream(Contents.of(Content.ImageBytes(photo.toFile().readBytes()), Content.Text(TRANSCRIPTION_PROMPT)))
            .buffer(Channel.UNLIMITED)
            .onCompletion { cause -> if (cause != null) cancelProcess() }

    /** Prefers the GPU and falls back to the slower CPU on devices without a suitable driver. */
    private fun loadEngine(): Engine = try {
        createEngine(Backend.GPU())
    } catch (e: LiteRtLmJniException) {
        Log.w(LOG_TAG, "GPU not usable, falling back to the CPU", e)
        createEngine(Backend.CPU())
    }

    private fun createEngine(backend: Backend): Engine {
        val config = EngineConfig(
            modelPath = modelFile.path,
            backend = backend,
            visionBackend = backend,
            maxNumTokens = MAX_TOKENS,
            cacheDir = cacheDir.path,
        )
        return Engine(config).apply { initialize() }
    }

    private companion object {
        const val MAX_TOKENS = 4096

        /** Always picks the most likely word, because a transcription must not be creative. */
        val conversationConfig = ConversationConfig(
            samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
        )
    }
}
