package io.hildebrandt.slopscanner.event

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime

class EventTest {
    private val event = Event("Fest", day(2026, 3, 14))

    private fun endOf(event: Event) = event.endsAt?.toLocalDateTime(TimeZoneContext.System.currentTimeZone()).toString()

    @Test
    fun `whole days end at midnight`() {
        assertEquals("2026-03-15T00:00", endOf(event))
        assertEquals("2026-03-17T00:00", endOf(event.copy(lastDay = day(2026, 3, 16))))
    }

    @Test
    fun `an event can last until the next day`() = assertEquals("2026-03-15T02:00", endOf(event.copy(startTime = time(20), endTime = time(2))))

    @Test
    fun `an unknown end stays unknown`() = assertNull(event.copy(startTime = time(20)).endsAt)
}
