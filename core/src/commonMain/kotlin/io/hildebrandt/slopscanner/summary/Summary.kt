package io.hildebrandt.slopscanner.summary

/** What a document is about, in a few lines of [markdown]. The [source] identifies the summarized text and the language. */
data class Summary(val markdown: String, val source: String) {
    /** Whether the summary was written for exactly this [text] and in this [language]. */
    fun isOf(text: String, language: String): Boolean = source == fingerprintOf(text, language)

    companion object {
        fun of(text: String, language: String, markdown: String) = Summary(markdown, fingerprintOf(text, language))

        private fun fingerprintOf(text: String, language: String): String = fingerprintOf("$language\n$text")
    }
}
