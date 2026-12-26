package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.finding.FindingKind
import io.hildebrandt.slopscanner.finding.findAll

/** Everything longer is something else, no matter how many cards were scanned together. */
private const val MAX_WORDS = 500

/** Next to a number or an address, a card has little more than a name, a profession and a company. */
private const val MAX_WORDS_PER_FINDING = 12

/** Almost nothing but ways to reach someone, one of which is online. */
internal fun isBusinessCard(lines: List<String>): Boolean {
    val words = lines.sumOf { it.split(' ').size }
    if (words > MAX_WORDS) return false
    val findings = findAll(lines.joinToString("\n")).filter { it.kind != FindingKind.IBAN }
    val kinds = findings.map { it.kind }.toSet()
    return (FindingKind.EMAIL in kinds || FindingKind.WEBSITE in kinds) &&
        kinds.size > 1 && words <= findings.size * MAX_WORDS_PER_FINDING
}
