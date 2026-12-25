package io.hildebrandt.slopscanner.route

/** A web that only exists in a test. Remembers what it was asked. */
internal class FakeWeb(private val answer: suspend (address: String, form: String?) -> WebAnswer) : WebClient {
    val requests = mutableListOf<String>()

    override suspend fun fetch(address: String, form: String?, maxBytes: Int): WebAnswer {
        requests += address
        return answer(address, form)
    }
}

internal fun answering(text: String?, status: Int = 200) = FakeWeb { _, _ -> WebAnswer(status, text) }
