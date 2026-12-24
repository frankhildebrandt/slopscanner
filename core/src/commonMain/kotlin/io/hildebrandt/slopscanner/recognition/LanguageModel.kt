package io.hildebrandt.slopscanner.recognition

import kotlinx.coroutines.flow.Flow
import okio.Path

/** Recognized Markdown. [truncated] is true if the page did not fit and text is missing at the end. */
data class Recognition(val markdown: String, val truncated: Boolean = false)

/** Recognizes print and handwriting with a local language model that writes Markdown itself. */
interface LanguageModel {
    /** It has to be downloaded first. */
    val isInstalled: Boolean

    /** Emits the whole text recognized so far. The last emission is the final result. */
    fun recognize(photo: Path): Flow<Recognition>
}

/** What the model is asked to do with a photo. */
val TRANSCRIPTION_PROMPT = """
    Transcribe all text in this image exactly as written, in its original language. Do not translate, correct, summarize or add anything.
    Output GitHub-flavored Markdown that reproduces the visible formatting: # headings by size, **bold**, *italic*, bullet and numbered lists, and tables.
    Write [?] for a word you cannot read. Output only the Markdown, without a code fence.
""".trimIndent()
