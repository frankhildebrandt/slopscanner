package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MapLabelsTest {
    @Test
    fun `names of places are cleaned of everything around them`() {
        val names = mapOf(
            "Piz Bernina" to "Piz Bernina",
            "△ Monte Vago 3059 m" to "Monte Vago",
            "Karlsquelle (966 m)" to "Karlsquelle",
            "B Rotondohütte" to "Rotondohütte",
            "→ Val dell'Orsera" to "Val dell'Orsera",
            "St-Brais" to "St-Brais",
            "Étang de Bollement" to "Étang de Bollement",
            "la Rösa" to "la Rösa",
            "Pt. 2461 Lago Vago" to "Pt. Lago Vago",
        )
        assertEquals(names, names.keys.associateWith(::placeName))
    }

    @Test
    fun `everything else stays on the device`() {
        val others = listOf(
            "2461", "1 km", "12:30", "A", "Bus", "frank@example.org", "www.example.org", "https://example.org/route", "example.ch",
            "Tel. 081 123 45 67", "+41 81 123 45 67", "Die Wanderung führt über den Pass ins nächste Tal", "der weg", "Abstieg: steil",
            "Start = Ziel", "Ein sehr langer Name der niemals auf einer Karte steht",
        )
        assertEquals(emptyList(), others.mapNotNull(::placeName))
    }

    @Test
    fun `the names next to the line come first and lines of one name are joined at the end`() {
        val reading = PageReading(
            Box(0, 0, 400, 300),
            listOf(listOf(line("Realp", 300, 20)), listOf(line("Pizzo", 100, 100), line("Lucendro", 95, 118)), listOf(line("Airolo", 100, 280))),
            confidence = 1f,
        )
        val labels = findLabels(reading, way(0, 125, 200, 125)) { it }
        assertEquals(listOf("Lucendro", "Pizzo", "Realp", "Airolo", "Pizzo Lucendro"), labels.map { it.name })
    }

    @Test
    fun `an empty line has no name`() = assertNull(placeName(" · "))

    private fun line(text: String, left: Int, top: Int) =
        TextLine(listOf(Word(text, Box(left, top, left + 8 * text.length, top + 14))), centerY = top + 7, height = 14)
}
