package io.hildebrandt.slopscanner.route

/** Letters with marks and what they look like without them. The text recognition often loses or invents such marks. */
private val PLAIN_LETTERS: Map<Char, String> = listOf(
    "àáâãäåāăą" to "a", "çćč" to "c", "ďđ" to "d", "èéêëēęě" to "e", "ìíîïīı" to "i", "łľ" to "l", "ñńň" to "n",
    "òóôõöøō" to "o", "ŕř" to "r", "śšş" to "s", "ťţ" to "t", "ùúûüūůű" to "u", "ýÿ" to "y", "źżž" to "z",
    "ß" to "ss", "æ" to "ae", "œ" to "oe",
).flatMap { (marked, plain) -> marked.map { it to plain } }.toMap()

/** The same for all spellings of a [name] that only differ in capitals, marks, spaces and signs. */
internal fun foldName(name: String): String = buildString(name.length) {
    for (letter in name.lowercase()) when (letter) {
        in 'a'..'z', in '0'..'9' -> append(letter)
        else -> PLAIN_LETTERS[letter]?.let(::append)
    }
}

/** How many letters have to be changed, added or left out to turn [a] into [b]. Any number above the [limit] only means that it is more. */
internal fun editDistance(a: String, b: String, limit: Int): Int {
    if (a.length - b.length !in -limit..limit) return limit + 1
    var above = IntArray(b.length + 1) { it }
    var row = IntArray(b.length + 1)
    for (i in 1..a.length) {
        row[0] = i
        for (j in 1..b.length) {
            val changed = above[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1
            row[j] = minOf(changed, above[j] + 1, row[j - 1] + 1)
        }
        if (row.min() > limit) return limit + 1
        above = row.also { row = above }
    }
    return above[b.length]
}
