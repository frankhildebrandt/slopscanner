package io.hildebrandt.slopscanner.recognition

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import okio.IOException
import okio.Path

/** Runs the language model. It is written in Swift, where there are no Kotlin flows but callbacks. */
interface Transcriber {
    /** It has to be downloaded first. */
    val isInstalled: Boolean

    /**
     * Lets the model answer the [prompt]. If it is about a [photo], the path of that is given. [onOutput] gets
     * everything written so far, [onEnd] whether the answer was too long, or null if it failed.
     */
    fun start(photo: String?, prompt: String, onOutput: (String) -> Unit, onEnd: (truncated: Boolean?) -> Unit)

    fun stop()
}

/** Makes a [transcriber] available to the core. */
internal class TranscribingModel(private val transcriber: Transcriber) : LanguageModel {
    override val isInstalled: Boolean get() = transcriber.isInstalled

    override fun answer(prompt: String, photo: Path?): Flow<ModelAnswer> = callbackFlow {
        var markdown = ""
        transcriber.start(
            photo = photo?.toString(),
            prompt = prompt,
            onOutput = { output ->
                markdown = cleanModelOutput(output)
                trySend(ModelAnswer(markdown))
            },
            onEnd = { truncated ->
                if (truncated != null) trySend(ModelAnswer(markdown, truncated))
                close(if (truncated == null) IOException("The language model failed") else null)
            },
        )
        awaitClose { transcriber.stop() }
    }.buffer(Channel.UNLIMITED)
}
