package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.replaceText
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyLimitTest {
    private val file = newFolder() / "searches.properties"
    private var today = LocalDate(2026, 12, 31)

    private fun limit() = DailyLimit(file) { today }

    @Test
    fun `the limit is reached after the last search of the day even if the app is started again`() {
        repeat(SEARCHES_PER_DAY) {
            assertFalse(limit().isReached)
            limit().add()
        }
        assertTrue(limit().isReached)
    }

    @Test
    fun `a new day starts from zero`() {
        repeat(SEARCHES_PER_DAY) { limit().add() }
        today = LocalDate(2027, 1, 1)
        assertFalse(limit().isReached)
        limit().add()
        assertFalse(limit().isReached)
    }

    @Test
    fun `a damaged file does not block the search`() {
        file.replaceText("day=2026-12-31\ncount=many")
        assertFalse(limit().isReached)
    }
}
