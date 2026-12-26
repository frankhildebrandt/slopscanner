package io.hildebrandt.slopscanner.summary

import io.hildebrandt.slopscanner.recognition.LanguageModel
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.onEach

/** The model has room for 4096 tokens. The rest is for the prompt and the answer. */
private const val MAX_TOKENS = 2800

/** What the model has written so far. A long text is read in several parts first, counted from 0. */
data class WritingProgress(val text: String = "", val part: Int = 0, val partCount: Int = 1)

/** Lets the language model summarize texts of any length and answer questions about them. */
class TextAssistant(private val model: LanguageModel) {
    /** The [language] is the English name of the one to write in. */
    suspend fun summarize(text: String, language: String, onProgress: (WritingProgress) -> Unit): String =
        work(summaryTask(language), text, onProgress)

    /** Answers in the [language], given by its English name, unless the [question] asks for another one. */
    suspend fun answer(question: String, text: String, language: String, onProgress: (WritingProgress) -> Unit): String =
        work(questionTask(question, language), text, onProgress)

    /**
     * A text that is too long is replaced by notes about its parts until it fits. Parts that do not help are left out.
     * If none does, the first one is enough for the model to say so.
     */
    private suspend fun work(task: TextTask, text: String, onProgress: (WritingProgress) -> Unit): String {
        val parts = splitText(text, MAX_TOKENS)
        if (parts.size == 1) return ask(task.whole, parts.single()) { onProgress(WritingProgress(it)) }
        val notes = parts.mapIndexed { index, part ->
            ask(task.part, part) { onProgress(WritingProgress(it, index, parts.size)) }
        }.filter { it != NOTHING }.joinToString("\n\n").ifEmpty { parts.first() }
        check(notes.length < text.length) { "The notes are longer than the text" }
        return work(task, notes, onProgress)
    }

    /** An answer that does not come to an end is of no use, because then the model has got stuck. */
    private suspend fun ask(prompt: String, text: String, onOutput: (String) -> Unit): String {
        val answer = model.answer("$prompt\n\nText:\n$text").conflate().onEach { onOutput(it.markdown) }.last()
        check(!answer.truncated && answer.markdown.isNotBlank()) { "The answer is incomplete" }
        return answer.markdown
    }
}
