package io.hildebrandt.slopscanner.route

import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM

/** A web that only exists in a test. Remembers what it was asked. */
internal class FakeWeb(private val answer: suspend (address: String, form: String?) -> WebAnswer) : WebClient {
    val requests = mutableListOf<String>()

    override suspend fun fetch(address: String, form: String?, maxBytes: Int): WebAnswer {
        requests += address
        return answer(address, form)
    }

    /** The answer is the name of a file on the disk. */
    override suspend fun download(address: String, file: Path, show: (Double) -> Unit) {
        requests += address
        val answer = answer(address, null)
        show(0.5)
        if (answer.status != OK) throw IOException("The server says ${answer.status}")
        FileSystem.SYSTEM.copy(checkNotNull(answer.text).toPath(), file)
    }
}

internal fun answering(text: String?, status: Int = 200) = FakeWeb { _, _ -> WebAnswer(status, text) }
