package io.hildebrandt.slopscanner.summary

import kotlinx.datetime.LocalDate

/** Keeps room for the text and the answer. */
private const val MAX_QUESTION_LENGTH = 500

/** Counts the same way in both apps and never sends half of a supplementary character to the model. */
fun limitedQuestion(text: String): String = text.take(MAX_QUESTION_LENGTH).trimEnd { it.isHighSurrogate() }

/** What the model writes about a part that does not help. Otherwise it would claim that the whole text says nothing. */
internal const val NOTHING = "-"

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
    require(question.isNotBlank() && question.length <= MAX_QUESTION_LENGTH) { "Invalid question length" }
    val request = "Request: $question"
    val rules = "Write in $language, unless the request asks for another language. $FACTS $FORMAT"
    return TextTask(
        whole = "Fulfil the request about the text below. If the text does not contain what is needed for that, say so. $rules\n\n$request",
        part = "The text below is one part of a longer document. Does it contain anything that helps to fulfil the request? " +
            "If not, answer only with \"$NOTHING\" and nothing else. " +
            "If it does, note that as at most six short bullet points. $rules\n\n$request",
    )
}

/** Asks for the events after the day [scannedOn] in the form that EventNotes can read. The [language] is the one for the titles. */
internal fun eventPrompt(scannedOn: LocalDate, language: String): String = """
    List all events, appointments and deadlines in the text below that are after $scannedOn. Go through the text from beginning to end and leave none out. In a table, every row with a date is one.
    Write one line for each, with exactly these six fields, and "-" for what the text does not tell:
    first day | last day | start time | end time | title | place
    Write days as YYYY-MM-DD and times as HH:MM with 24 hours. Take the day from the same sentence or row as the event. If its year is missing, take the next one after $scannedOn.
    The title says in a few words in $language what takes place or is due, with all names as they are written.
    Do not add anything that is not in the text. If there is nothing to list, answer only with "$NOTHING". Output no heading, no table and no code fence.
""".trimIndent()
