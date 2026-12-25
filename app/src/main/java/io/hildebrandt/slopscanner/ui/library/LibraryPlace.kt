package io.hildebrandt.slopscanner.ui.library

import io.hildebrandt.slopscanner.finding.FindingKind

/** What the library shows as long as the user does not search. */
sealed interface LibraryPlace {
    /** The way to all others. */
    data object Start : LibraryPlace

    data object Scans : LibraryPlace

    /** Everything of a [kind] that was found in any scan. */
    data class Directory(val kind: FindingKind) : LibraryPlace
}
