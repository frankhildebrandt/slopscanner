package io.hildebrandt.slopscanner.summary

import io.hildebrandt.slopscanner.recognition.LanguageModel
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.onEach

/** The model has room for 4096 tokens. The rest is for the prompt and the answer. */
private const val MAX_TOKENS = 2800

private const val RULES =
    "Write in the language of the text. Copy names, dates, numbers and amounts exactly as they are written. " +
        "Do not add anything that is not in the text. Output only Markdown, without a heading and without a code fence."

private const val SUMMARY_PROMPT =
    "Summarize the text below. Begin with one or two sentences that say what it is and what it is about. " +
        "Then list its most important points as at most six short bullet points. $RULES"

private const val PART_PROMPT =
    "The text below is one part of a longer document. Note its most important points as at most six short bullet points. $RULES"

/** What the model has written so far. A long text is read in several parts first, counted from 0. */
data class SummaryProgress(val text: String = "", val part: Int = 0, val partCount: Int = 1)

/** Lets the language model summarize texts of any length. */
class Summarizer(private val model: LanguageModel) {
    /** A text that is too long is replaced by notes about its parts until it fits. */
    suspend fun summarize(text: String, onProgress: (SummaryProgress) -> Unit): String {
        val parts = splitText(text, MAX_TOKENS)
        if (parts.size == 1) return ask(SUMMARY_PROMPT, parts.single()) { onProgress(SummaryProgress(it)) }
        val notes = parts.mapIndexed { index, part ->
            ask(PART_PROMPT, part) { onProgress(SummaryProgress(it, index, parts.size)) }
        }.joinToString("\n\n")
        check(notes.length < text.length) { "The notes are longer than the text" }
        return summarize(notes, onProgress)
    }

    /** An answer that does not come to an end is of no use, because then the model has got stuck. */
    private suspend fun ask(prompt: String, text: String, onOutput: (String) -> Unit): String {
        val answer = model.answer("$prompt\n\n$text").conflate().onEach { onOutput(it.markdown) }.last()
        check(!answer.truncated && answer.markdown.isNotBlank()) { "The summary is incomplete" }
        return answer.markdown
    }
}
