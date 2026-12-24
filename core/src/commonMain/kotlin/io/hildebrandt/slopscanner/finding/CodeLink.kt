package io.hildebrandt.slopscanner.finding

private val LINK = Regex("""(?:https?://|mailto:|tel:|sms:)\S+""", RegexOption.IGNORE_CASE)

/** What a code with this [content] opens. Null if it holds something else, like the signature of a cash register. */
internal fun codeLink(content: String): String? = content.trim().takeIf(LINK::matches)
