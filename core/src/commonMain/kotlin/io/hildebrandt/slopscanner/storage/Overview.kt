package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.finding.Finding
import io.hildebrandt.slopscanner.finding.FindingKind

private const val MAX_RECENT = 8

/** How many scans are of a [kind]. */
class KindCount(val kind: DocumentKind, val count: Int)

/** A [finding] and the [scans] it is in, the newest first. */
class DirectoryEntry(val finding: Finding, val scans: List<Scan>)

/** Everything of a [kind] that was found in any scan. */
class DirectorySection(val kind: FindingKind, val entries: List<DirectoryEntry>)

/** What the start screen shows: the [recent] scans, the [kinds] that occur, and a [directory] of what was found in the scans. */
class Overview(val recent: List<Scan>, val kinds: List<KindCount>, val directory: List<DirectorySection>) {
    fun entriesOf(kind: FindingKind): List<DirectoryEntry> = directory.find { it.kind == kind }?.entries.orEmpty()
}

/** Sums up scans, which have to be in order, the newest first. Those without a kind are not counted. */
fun List<Scan>.toOverview(): Overview = Overview(take(MAX_RECENT), countKinds(), collectFindings())

private fun List<Scan>.countKinds(): List<KindCount> = groupingBy { it.kind }.eachCount()
    .filterKeys { it != DocumentKind.OTHER }
    .map { (kind, count) -> KindCount(kind, count) }
    .sortedBy { it.kind }

/** The same phone number or address is usually in several letters, but it gets only one entry. */
private fun List<Scan>.collectFindings(): List<DirectorySection> =
    flatMap { scan -> scan.findings.map { it to scan } }
        .groupBy { (finding) -> finding.kind to finding.identity }
        .values.map { found -> DirectoryEntry(found.first().first, found.map { (_, scan) -> scan }) }
        .groupBy { it.finding.kind }
        .map { (kind, entries) -> DirectorySection(kind, entries) }
        .sortedBy { it.kind }
