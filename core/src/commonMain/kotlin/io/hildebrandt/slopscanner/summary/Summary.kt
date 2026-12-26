package io.hildebrandt.slopscanner.summary

import okio.ByteString.Companion.encodeUtf8

/** What a document is about, in a few lines of [markdown]. The [source] identifies the summarized text and the language. */
data class Summary(val markdown: String, val source: String) {
    /** Whether the summary was written for exactly this [text] and in this [language]. */
    fun isOf(text: String, language: String): Boolean = source == fingerprint(text, language)

    companion object {
        fun of(text: String, language: String, markdown: String) = Summary(markdown, fingerprint(text, language))

        private fun fingerprint(text: String, language: String): String = "$language\n$text".encodeUtf8().sha256().hex()
    }
}
