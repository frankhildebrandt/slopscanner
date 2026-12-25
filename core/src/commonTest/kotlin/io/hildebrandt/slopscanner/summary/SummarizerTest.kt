package io.hildebrandt.slopscanner.summary

import io.hildebrandt.slopscanner.recognition.LanguageModel
import io.hildebrandt.slopscanner.recognition.ModelAnswer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okio.Path

/** Too long for a single question. */
private val LONG_TEXT = "A line of a book.\n".repeat(1000)

class SummarizerTest {
    @Test
    fun `a short text is summarized at once`() = runTest {
        val model = Model { ModelAnswer("summary") }
        assertEquals("summary", Summarizer(model).summarize("text") {})
        assertEquals(1, model.questions.size)
    }

    @Test
    fun `a long text is summarized from notes about its parts`() = runTest {
        val model = Model { question -> ModelAnswer(if (LONG_TEXT.lines().first() in question) "note" else "summary") }
        val progress = mutableListOf<SummaryProgress>()
        assertEquals("summary", Summarizer(model).summarize(LONG_TEXT, progress::add))
        val partCount = model.questions.size - 1
        assertEquals(List(partCount) { SummaryProgress("note", it, partCount) } + SummaryProgress("summary"), progress)
        assertEquals(List(partCount) { "note" }, model.questions.last().lines().filter { it == "note" })
    }

    @Test
    fun `an answer without an end or without a text is not a summary`() = runTest {
        for (answer in listOf(ModelAnswer("and and and", truncated = true), ModelAnswer(""))) {
            assertFailsWith<IllegalStateException> { Summarizer(Model { answer }).summarize("text") {} }
        }
    }

    @Test
    fun `notes that do not get shorter are given up`() = runTest {
        assertFailsWith<IllegalStateException> { Summarizer(Model { ModelAnswer(LONG_TEXT) }).summarize(LONG_TEXT) {} }
    }
}

private class Model(private val answerTo: (String) -> ModelAnswer) : LanguageModel {
    val questions = mutableListOf<String>()
    override val isInstalled = true

    override fun answer(prompt: String, photo: Path?): Flow<ModelAnswer> {
        questions += prompt
        return flowOf(answerTo(prompt))
    }
}
