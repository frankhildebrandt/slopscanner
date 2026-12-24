package io.hildebrandt.slopscanner.document

private const val AMOUNT = """\d[.,]\s?\d{2}(?!\d)"""
private const val RECEIPT = """rechnung|quittung|kassenbon|bon|beleg|invoice|receipt|check|factura(?: simplificada)?|recibo|ticket"""

/** A line that announces a receipt, with a number at most. A letter only mentions one in a sentence. */
private val RECEIPT_LINE = Regex("""\W*(?:$RECEIPT)\b(?:[\s:.#*-]|n[ro]\b|no\b|nummer|number|\S*\d\S*)*""", RegexOption.IGNORE_CASE)
private val TOTAL_LINE = Regex("""\b(?:summe|gesamt\p{L}*|total|importe|zu zahlen|endbetrag|rechnungsbetrag)\b.*$AMOUNT""", RegexOption.IGNORE_CASE)
private val AMOUNT_ANYWHERE = Regex(AMOUNT)

private val DATE_LABEL = Regex("""datum|date|fecha""", RegexOption.IGNORE_CASE)
private val OTHER_DATE = Regex(
    """anreise|abreise|fällig|zahlbar|\bbis\b|liefer|leistung|gebur|\bdue\b|arrival|departure|check-?(in|out)|vencimiento|entrada|salida""",
    RegexOption.IGNORE_CASE,
)
private val MARKUP = Regex("""[|*#\\\s]+""")

/**
 * Names a receipt or an invoice so that it can be filed, like "2026-03-14 Hotel Adler". Returns null for
 * other documents, or if the date or the issuer cannot be found.
 */
fun receiptTitle(markdown: String): String? {
    val lines = markdown.lines().map { it.replace(MARKUP, " ").trim() }.filter { it.isNotEmpty() }
    if (!isReceipt(lines)) return null
    val date = findReceiptDate(lines) ?: return null
    val issuer = findIssuer(lines) ?: return null
    return "$date $issuer"
}

fun isReceiptWord(line: String): Boolean = RECEIPT_LINE.matches(line)

private fun isReceipt(lines: List<String>): Boolean =
    lines.any { TOTAL_LINE.containsMatchIn(it) } ||
        lines.any { isReceiptWord(it) } && lines.any { AMOUNT_ANYWHERE.containsMatchIn(it) }

/** The labelled date, or else the latest one, because services are paid for after they were provided. */
private fun findReceiptDate(lines: List<String>) = lines
    .flatMap { findDates(it, isMonthFirst = lines.any { line -> '$' in line }) }
    .filterNot { OTHER_DATE.containsMatchIn(it.label) }
    .let { dates -> dates.find { DATE_LABEL.containsMatchIn(it.label) } ?: dates.maxByOrNull { it.date } }
    ?.date
