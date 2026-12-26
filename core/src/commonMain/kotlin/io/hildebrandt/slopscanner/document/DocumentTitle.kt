package io.hildebrandt.slopscanner.document

private const val MAX_LENGTH = 60
private val FORBIDDEN_IN_FILE_NAMES = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

/** What a receipt or an invoice is filed as, the first heading, or else the first line. Null if the document is empty. */
fun documentTitle(markdown: String, tags: Set<DocumentTag>): String? =
    (if (DocumentTag.RECEIPT in tags || DocumentTag.INVOICE in tags) receiptTitle(markdown) else null) ?: firstHeading(markdown)

private fun firstHeading(markdown: String): String? {
    val lines = markdown.replace('|', ' ').lines().filter { plainWords(it).isNotEmpty() }
    val line = lines.firstOrNull { it.startsWith('#') } ?: lines.firstOrNull() ?: return null
    return plainWords(line).joinToString(" ").shortenedTo(MAX_LENGTH)
}

/** Ends with a whole word if something has to be left out. */
internal fun String.shortenedTo(maxLength: Int): String =
    if (length <= maxLength) this else take(maxLength).substringBeforeLast(' ') + " …"

/** Turns a title into a file name that is valid on all common systems. */
fun fileNameOf(title: String): String = title.replace(FORBIDDEN_IN_FILE_NAMES, " ").trim(' ', '.', '…')
