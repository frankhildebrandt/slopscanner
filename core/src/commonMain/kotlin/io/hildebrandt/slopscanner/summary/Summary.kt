package io.hildebrandt.slopscanner.summary

import okio.ByteString.Companion.encodeUtf8

/** What a document is about, in a few lines of [markdown]. The [source] identifies the text that was summarized. */
data class Summary(val markdown: String, val source: String) {
    /** Whether the summary was written for exactly this [text]. */
    fun isOf(text: String): Boolean = source == fingerprint(text)

    companion object {
        fun of(text: String, markdown: String) = Summary(markdown, fingerprint(text))

        private fun fingerprint(text: String): String = text.encodeUtf8().sha256().hex()
    }
}
