package io.hildebrandt.slopscanner.finding

private val EMAIL = Regex("""[\p{L}\d][\p{L}\d._%+-]*@[\p{L}\d-]+(?:\.[\p{L}\d-]+)*\.\p{L}{2,}""")

private const val PATH = """(?:[/?][^\s<>()"]*)?"""
private const val DOMAIN = """[\p{L}\d-]{2,}(?:\.[\p{L}\d-]+)*"""

/** With a protocol, with www, which the text recognition likes to put a space behind, or with one of the usual endings. */
private val WEBSITE = Regex(
    """(?<![\p{L}\d@._-])(?:https?://[^\s<>()"]+|[Ww]{3}\. ?$DOMAIN\.\p{L}{2,}$PATH|$DOMAIN\.(?:de|com|org|net|eu|info|at|ch|es)$PATH(?![\p{L}\d@]|[.-][\p{L}\d]))""",
)
private const val END_OF_SENTENCE = ".,;:!?'"

internal fun findEmails(line: String): List<Finding> =
    EMAIL.findAll(line).map { Finding(FindingKind.EMAIL, it.value, "mailto:" + it.value) }.toList()

internal fun findWebsites(line: String): List<Finding> = WEBSITE.findAll(line).map { match ->
    val address = match.value.replace(" ", "").trimEnd { it in END_OF_SENTENCE }
    Finding(FindingKind.WEBSITE, address, if ("://" in address) address else "https://$address")
}.toList()
