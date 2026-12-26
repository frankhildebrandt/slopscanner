package io.hildebrandt.slopscanner.recognition

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class TranscriberTest {
    @Test
    fun `a cancelled reader stops only its own transcription`() = runTest {
        val calls = mutableListOf<String>()
        val transcriber = object : Transcriber {
            override val isInstalled = true

            override fun start(photo: String?, prompt: String, onOutput: (String) -> Unit, onEnd: (Boolean?) -> Unit) {
                calls += prompt
                if (prompt == "second") {
                    repeat(100) { onOutput("word $it") }
                    onOutput("Last word")
                    onEnd(true)
                }
            }

            override fun stop() { calls += "stop" }
        }
        val model = TranscribingModel(transcriber)
        val first = async { model.answer("first").last() }
        val second = async { model.answer("second").last() }
        runCurrent()
        assertEquals(listOf("first"), calls)
        first.cancelAndJoin()
        assertEquals(ModelAnswer("Last word", truncated = true), second.await())
        assertEquals(listOf("first", "stop", "second", "stop"), calls)
    }
}
