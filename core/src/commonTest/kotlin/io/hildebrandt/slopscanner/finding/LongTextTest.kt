package io.hildebrandt.slopscanner.finding

import io.hildebrandt.slopscanner.contact.findContact
import io.hildebrandt.slopscanner.event.findEvents
import io.hildebrandt.slopscanner.stay.findStay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

private const val SENTENCE = "Er lag auf seinem harten Rücken und sah, wenn er den Kopf ein wenig hob, seinen gewölbten, braunen Bauch. "

/** The start screen waits until every page of every scan has been searched. */
class LongTextTest {
    private val page = List(5) { SENTENCE.repeat(8) }.joinToString("\n\n")

    @Test
    fun `a page of a book is searched fast`() {
        val time = measureTime {
            assertEquals(emptyList(), findAll(page))
            findStay(page, listOf(Finding(FindingKind.PIN, "4711", link = null)), LocalDate(2026, 12, 26))
            findContact(page)
            findEvents(page, title = null, LocalDateTime(2026, 12, 26, 12, 0))
        }
        assertTrue(time < 5.seconds, "It took $time")
    }

    @Test
    fun `a phone number is found in the middle of a long line`() =
        assertEquals(listOf("+49 221 555 0142", "0221 555 0143"), findAll("$SENTENCE Tel. +49 221 555 0142, $SENTENCE T 0221 555 0143 $SENTENCE").map { it.text })
}
