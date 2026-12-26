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

    @Test
    fun `the same word can begin two different place names`() {
        val left = listOf(line("Pizzo", 100, 100), line("Rotondo", 95, 118))
        val right = listOf(line("Pizzo", 300, 100), line("Lucendro", 295, 118))
        val reading = PageReading(Box(0, 0, 400, 300), listOf(left, right), confidence = 1f)
        val labels = findLabels(reading, way(100, 100, 300, 100)) { it }
        assertEquals(listOf("Pizzo", "Rotondo", "Lucendro", "Pizzo Rotondo", "Pizzo Lucendro"), labels.map { it.name })
    }

    @Test
    fun `repeated labels and their combinations do not create a third landmark`() {
        val lines = listOf(line("Realp", 100, 100), line("REALP", 200, 190), line("Airolo", 100, 118))
        val reading = PageReading(Box(0, 0, 400, 300), listOf(lines), confidence = 1f)
        assertEquals(listOf("Realp", "Airolo"), findLabels(reading, way(0, 100, 100, 100, 200, 100)) { it }.map { it.name })
    }

    @Test
    fun `joined names stay short and the closest twenty places win`() {
        val lines = listOf(line("Rifugio dei Monti", 100, 100), line("Passo del Lago", 100, 118), line("Realp", 200, 210))
        fun labels(lines: List<TextLine>): List<String> {
            val reading = PageReading(Box(0, 0, 400, 800), listOf(lines), confidence = 1f)
            return findLabels(reading, way(0, 100, 200, 100)) { it }.map { it.name }
        }
        assertEquals(lines.map { it.text }, labels(lines))
        val many = ('A'..'Z').mapIndexed { index, letter -> line("Berg$letter", 100, 100 + 24 * index) }
        assertEquals(many.take(20).map { it.text }, labels(many.reversed()))
    }

    private fun line(text: String, left: Int, top: Int) =
        TextLine(listOf(Word(text, Box(left, top, left + 8 * text.length, top + 14))), centerY = top + 7, height = 14)
}
