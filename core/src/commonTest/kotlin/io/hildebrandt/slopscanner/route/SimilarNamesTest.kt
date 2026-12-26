package io.hildebrandt.slopscanner.route

import kotlin.test.Test
import kotlin.test.assertEquals

class SimilarNamesTest {
    @Test
    fun `marks and capitals and signs make no difference`() {
        for ((name, folded) in listOf("Hüenderstock" to "huenderstock", "Pré-Petitjean" to "prepetitjean", "Großer Mythen" to "grossermythen", "L'Étang" to "letang")) {
            assertEquals(folded, foldName(name))
        }
    }

    @Test
    fun `mistakes are counted`() {
        for ((read, printed, mistakes) in listOf(
            Triple("locendro", "lucendro", 1), Triple("goberstatel", "oberstafel", 2), Triple("realp", "realp", 0), Triple("rotondohuttee", "rotondohutte", 1),
        )) {
            assertEquals(mistakes, editDistance(read, printed, limit = 2))
            assertEquals(mistakes, editDistance(printed, read, limit = 2))
        }
    }

    @Test
    fun `more mistakes than allowed are not counted any further`() {
        assertEquals(2, editDistance("goberstatel", "oberstafel", limit = 1))
        assertEquals(2, editDistance("realp", "realpstrasse", limit = 1))
        assertEquals(1, editDistance("chur", "thun", limit = 0))
    }
}
