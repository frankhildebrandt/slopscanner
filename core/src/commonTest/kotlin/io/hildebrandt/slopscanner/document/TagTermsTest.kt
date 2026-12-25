package io.hildebrandt.slopscanner.document

import kotlin.test.assertEquals
import kotlin.test.Test

class TagTermsTest {
    @Test
    fun `a line keeps only its words`() = assertEquals(" tv köln 1861 e v ", termForm("TV  Köln (1861) e.V."))

    @Test
    fun `terms are written like the lines they are looked up in`() =
        assertEquals(emptyList(), allTerms().filter { termForm(it).trim() != it.trim() })

    @Test
    fun `one word never counts as two hints`() {
        for ((tag, terms) in TERMS) {
            val repeated = terms.hints.filter { hint -> terms.hints.count { hint in it } > 1 }
            assertEquals(emptyList(), repeated, tag.name)
        }
    }

    @Test
    fun `a title needs a short line and hints need company`() {
        val terms = TagTerms(titles = "vertrag", hints = "miete|kaution")
        assertEquals(true, terms.fit(" mietvertrag ", ""))
        assertEquals(false, terms.fit("", " mietvertrag "))
        assertEquals(false, terms.fit("", " miete miete "))
        assertEquals(true, terms.fit("", " miete und kaution "))
    }

    private fun allTerms() = TERMS.values.flatMap { it.titles + it.hints }
}
