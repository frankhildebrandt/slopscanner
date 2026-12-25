package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.storage.parseProperties
import io.hildebrandt.slopscanner.storage.replaceText
import io.hildebrandt.slopscanner.storage.toProperties
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.todayIn
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.SYSTEM
import kotlin.time.Clock

/** How many routes can be searched for in a day, because free services answer the questions. */
const val SEARCHES_PER_DAY = 5

private const val DAY_KEY = "day"
private const val COUNT_KEY = "count"

/** Counts the searches of a day in a [file]. A new day starts at midnight where the user is, which [today] tells. */
internal class DailyLimit(
    private val file: Path,
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZoneContext.System.currentTimeZone()) },
) {
    val isReached: Boolean get() = count() >= SEARCHES_PER_DAY

    /** If the disk is full, the search is not counted. */
    fun add() {
        val entries = mapOf(DAY_KEY to today().toString(), COUNT_KEY to (count() + 1).toString())
        try {
            FileSystem.SYSTEM.createDirectories(checkNotNull(file.parent))
            file.replaceText(entries.toProperties())
        } catch (_: IOException) {
        }
    }

    private fun count(): Int = try {
        val entries = parseProperties(FileSystem.SYSTEM.read(file) { readUtf8() })
        entries[COUNT_KEY]?.toIntOrNull()?.takeIf { entries[DAY_KEY] == today().toString() } ?: 0
    } catch (_: IOException) {
        0
    }
}
