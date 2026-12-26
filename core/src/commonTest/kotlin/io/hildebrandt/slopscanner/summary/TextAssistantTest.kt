package io.hildebrandt.slopscanner.summary

import io.hildebrandt.slopscanner.recognition.LanguageModel
import io.hildebrandt.slopscanner.recognition.ModelAnswer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okio.Path

/** Too long for a single question. */
private val LONG_TEXT = "A line of a book.\n".repeat(1000)

private const val LANGUAGE = "Spanish"

class TextAssistantTest {
    @Test
    fun `questions are limited without splitting a character`() {
        val prefix = "A".repeat(499)
        assertEquals(prefix, limitedQuestion(prefix + "🌲?"))
        assertEquals(prefix + "?", limitedQuestion(prefix + "?!"))
    }

    @Test
    fun `an empty text or an invalid question starts no model work`() = runTest {
        val model = Model { error("must not start") }
        val assistant = TextAssistant(model)
        assertFailsWith<IllegalStateException> { assistant.summarize("\n ", LANGUAGE) {} }
        for (question in listOf(" ", "a".repeat(501))) {
            assertFailsWith<IllegalArgumentException> { assistant.answer(question, "text", LANGUAGE) {} }
        }
        assertTrue(model.questions.isEmpty())
    }

    @Test
    fun `a short text is summarized at once`() = runTest {
        val model = Model { ModelAnswer("summary") }
        assertEquals("summary", TextAssistant(model).summarize("text", LANGUAGE) {})
        assertEquals(1, model.questions.size)
    }

    @Test
    fun `a long text is summarized from notes about its parts`() = runTest {
        val model = Model { question -> ModelAnswer(if (LONG_TEXT.lines().first() in question) "note" else "summary") }
        val progress = mutableListOf<WritingProgress>()
        assertEquals("summary", TextAssistant(model).summarize(LONG_TEXT, LANGUAGE, progress::add))
        val partCount = model.questions.size - 1
        assertEquals(List(partCount) { WritingProgress("note", it, partCount) } + WritingProgress("summary"), progress)
        assertEquals(List(partCount) { "note" }, model.questions.last().lines().filter { it == "note" })
    }

    @Test
    fun `everything is written in the given language`() = runTest {
        val model = Model { question -> ModelAnswer(if (LONG_TEXT.lines().first() in question) "note" else "summary") }
        TextAssistant(model).summarize(LONG_TEXT, LANGUAGE) {}
        TextAssistant(model).answer("When?", LONG_TEXT, LANGUAGE) {}
        assertTrue(model.questions.all { "Write in $LANGUAGE" in it })
    }

    @Test
    fun `every part of a long text is read with the question in mind`() = runTest {
        val model = Model { question -> ModelAnswer(if (LONG_TEXT.lines().first() in question) "note" else "answer") }
        assertEquals("answer", TextAssistant(model).answer("When is it due?", LONG_TEXT, LANGUAGE) {})
        assertTrue(model.questions.size > 2 && model.questions.all { "When is it due?" in it })
    }

    @Test
    fun `parts that do not help are left out of the notes`() = runTest {
        val text = LONG_TEXT + "It is due tomorrow."
        val model = Model { question ->
            ModelAnswer(if ("due tomorrow" in question) "tomorrow" else if (LONG_TEXT.lines().first() in question) "-" else "answer")
        }
        assertEquals("answer", TextAssistant(model).answer("When?", text, LANGUAGE) {})
        assertTrue(model.questions.last().endsWith("Text:\ntomorrow"))
    }

    @Test
    fun `a long text without anything that helps is still answered`() = runTest {
        val model = Model { question -> ModelAnswer(if ("one part" in question) "-" else "not found") }
        assertEquals("not found", TextAssistant(model).answer("When?", LONG_TEXT, LANGUAGE) {})
    }

    @Test
    fun `every part of a long text has its own events`() = runTest {
        val text = "Fest am 14. März\n" + LONG_TEXT + "Ausflug am 21. März"
        val model = Model { question -> ModelAnswer(listOf("Fest", "Ausflug").find { "$it am" in question } ?: "-") }
        assertEquals("Fest\nAusflug", TextAssistant(model).listEvents(text, LocalDate(2026, 2, 13), LANGUAGE) {})
        assertTrue(model.questions.all { "2026-02-13" in it && LANGUAGE in it })
    }

    @Test
    fun `an answer without an end or without a text is not a summary`() = runTest {
        for (answer in listOf(ModelAnswer("and and and", truncated = true), ModelAnswer(""))) {
            assertFailsWith<IllegalStateException> { TextAssistant(Model { answer }).summarize("text", LANGUAGE) {} }
        }
    }

    @Test
    fun `notes that do not get shorter are given up`() = runTest {
        assertFailsWith<IllegalStateException> { TextAssistant(Model { ModelAnswer(LONG_TEXT) }).summarize(LONG_TEXT, LANGUAGE) {} }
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
