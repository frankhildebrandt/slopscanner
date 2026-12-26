package io.hildebrandt.slopscanner.summary

/** What the language model has written in [markdown] about a document because of the user's [question]. */
data class Answer(val question: String, val markdown: String)
