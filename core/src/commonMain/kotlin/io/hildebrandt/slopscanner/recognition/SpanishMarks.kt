package io.hildebrandt.slopscanner.recognition

/** An "i" in front of a capital letter at the start of an exclamation, as in "iQué bien!". */
private val MISREAD_MARK = Regex("""(?<=^|[.!?¡¿»"(]\s?|\n)i(?=\p{Lu}[^.!?\n]*!)""")

/** The recognizer does not know the inverted exclamation mark of Spanish and reads it as "i". */
fun restoreSpanishMarks(markdown: String): String = MISREAD_MARK.replace(markdown, "¡")
