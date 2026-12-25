package io.hildebrandt.slopscanner.summary

/** Keeps room for the text and the answer. */
const val MAX_QUESTION_LENGTH = 500

private const val FACTS =
    "Copy names, dates, numbers and amounts exactly as they are written. Do not add anything that is not in the text."

private const val FORMAT = "Output only Markdown, without a heading and without a code fence."

/** What the language model does with a [whole] text, or with each [part] of one that is too long to be read at once. */
internal class TextTask(val whole: String, val part: String)

/** The [language] is the English name of the one to write in. */
internal fun summaryTask(language: String): TextTask {
    val rules = "Write in $language, even if the text is in another language. $FACTS $FORMAT"
    return TextTask(
        whole = "Summarize the text below. Begin with one or two sentences that say what it is and what it is about. " +
            "Then list its most important points as at most six short bullet points. $rules",
        part = "The text below is one part of a longer document. " +
            "Note its most important points as at most six short bullet points. $rules",
    )
}

/** Does what the user asks for in a [question] of their own. It may ask for another language than the given one. */
internal fun questionTask(question: String, language: String): TextTask {
    val request = "Request: $question"
    val rules = "Write in $language, unless the request asks for another language. $FACTS $FORMAT"
    return TextTask(
        whole = "Fulfil the request about the text below. If the text does not contain what is needed for that, say so. $rules\n\n$request",
        part = "The text below is one part of a longer document. Note only what is needed from it to fulfil the request, " +
            "as at most six short bullet points. If there is nothing, write only \"-\". $rules\n\n$request",
    )
}
