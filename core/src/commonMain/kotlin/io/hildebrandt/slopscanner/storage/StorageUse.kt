package io.hildebrandt.slopscanner.storage

import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** The choices of how many days old a document has to be at least. The first one stands for all of them. */
val DOCUMENT_AGES = listOf(0, 7, 30, 90, 365)

/** The space that a scan takes, and whether some of its photos can still be compressed. */
data class ScanSize(val id: String, val bytes: Long, val isCompressible: Boolean)

/** What all [scans] take on the disk. */
class StorageUse(private val scans: List<ScanSize>) {
    val bytes: Long = scans.sumOf { it.bytes }

    fun countCompressible(minDays: Int): Int = findCompressible(minDays).size

    /** The ids of the scans that are at least so many days old and can still be compressed. */
    fun findCompressible(minDays: Int): List<String> {
        val newest = Clock.System.now() - minDays.days
        return scans.filter { it.isCompressible && Instant.fromEpochMilliseconds(it.id.toLong()) <= newest }.map { it.id }
    }
}
