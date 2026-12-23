package io.hildebrandt.slopscanner.recognition

import android.graphics.Bitmap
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
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Recognized Markdown. [truncated] is true if the page did not fit and text is missing at the end. */
data class Recognition(val markdown: String, val truncated: Boolean = false)

/** Recognizes print and handwriting with a local Gemma model that writes Markdown itself. */
class GemmaRecognizer(private val modelFile: File, private val cacheDir: File) {
    private val mutex = Mutex()
    private var engine: Engine? = null

    /** Emits the whole text recognized so far. The last emission is the final result. */
    fun recognize(photo: Bitmap): Flow<Recognition> = flow {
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
    private fun Conversation.transcribe(photo: Bitmap) =
        sendMessageStream(Contents.of(Content.ImageBytes(photo.toJpeg()), Content.Text(PROMPT)))
            .buffer(Channel.UNLIMITED)
            .onCompletion { cause -> if (cause != null) cancelProcess() }

    /** Prefers the GPU and falls back to the slower CPU on devices without a suitable driver. */
    private fun loadEngine(): Engine = try {
        createEngine(Backend.GPU())
    } catch (e: LiteRtLmJniException) {
        Log.w("Slopscanner", "GPU not usable, falling back to the CPU", e)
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

    private fun Bitmap.toJpeg(): ByteArray =
        ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }.toByteArray()

    private companion object {
        const val MAX_TOKENS = 4096
        const val JPEG_QUALITY = 92

        /** Always picks the most likely word, because a transcription must not be creative. */
        val conversationConfig = ConversationConfig(
            samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
        )

        val PROMPT = """
            Transcribe all text in this image exactly as written, in its original language. Do not translate, correct, summarize or add anything.
            Output GitHub-flavored Markdown that reproduces the visible formatting: # headings by size, **bold**, *italic*, bullet and numbered lists, and tables.
            Write [?] for a word you cannot read. Output only the Markdown, without a code fence.
        """.trimIndent()
    }
}
