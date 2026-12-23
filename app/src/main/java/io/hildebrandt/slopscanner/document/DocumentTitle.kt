package io.hildebrandt.slopscanner.document

private const val MAX_LENGTH = 60
private val FORBIDDEN_IN_FILE_NAMES = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

/** The first heading, or else the first line with text. Null if the document is empty. */
fun documentTitle(markdown: String): String? {
    val lines = markdown.lines().filter { plainWords(it).isNotEmpty() }
    val line = lines.firstOrNull { it.startsWith('#') } ?: lines.firstOrNull() ?: return null
    val title = plainWords(line).joinToString(" ")
    return if (title.length <= MAX_LENGTH) title else title.take(MAX_LENGTH).substringBeforeLast(' ') + " …"
}

/** Turns a title into a file name that is valid on all common systems. */
fun fileNameOf(title: String): String = title.replace(FORBIDDEN_IN_FILE_NAMES, " ").trim(' ', '.', '…')
