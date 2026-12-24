package io.hildebrandt.slopscanner.document

private const val MIN_INGREDIENTS = 3

/** Letters and invoices have page numbers as well, but only low ones. */
private const val MIN_BOOK_NUMBER = 10

private const val AMOUNT = """[\d½¼¾⅓⅔][\d½¼¾⅓⅔.,/–\s-]*"""
private const val SPOON = """el|tl|essl(?:öffel)?|teel(?:öffel)?|prisen?|pinch(?:es)?|tbsp|tsp|tablespoons?|teaspoons?|cups?|cucharad(?:it)?as?|cdas?|cdtas?|pizcas?|tazas?"""
private const val WEIGHT = """k?g|mg|ml|cl|dl|l|liter|litros?|gramm|gramos?|oz|lbs?|pck\.?|päckchen|becher|bund|zehen?|dosen?|cloves?|dientes?"""

/** A line with an amount, a unit and what it is about, like "½ TL Salz" or "200 g Mehl". */
private val INGREDIENT = Regex("""^\W*(?:$AMOUNT|(?:an?|eine?|una?)\s)(?:$SPOON|$WEIGHT)\b\.?\s+\p{L}""", RegexOption.IGNORE_CASE)
private val SPOONFUL = Regex("""$AMOUNT(?:$SPOON)\b""", RegexOption.IGNORE_CASE)
private val RECIPE_WORD = Regex("""^\W*(?:zutaten|zubereitung|ingredients|directions|method|ingredientes|preparación|elaboración)\b""", RegexOption.IGNORE_CASE)

private val FORMAL_SALUTATION = Regex("""^(?:sehr geehrte|dear (?:sir|madam)|to whom it may concern|estimad[oa]s? señor|muy señor)""", RegexOption.IGNORE_CASE)
private val SALUTATION = Regex("""^(?:liebe[rs]?|hallo|hi|guten tag|dear|hello|querid[oa]s?|estimad[oa]s?|hola)\b.{0,50}[,!:]$""", RegexOption.IGNORE_CASE)
private val CLOSING = Regex(
    """^(?:(?:mit )?(?:\p{L}+ ){0,2}gr[üu](?:ß|ss|b)(?:en?)?|hochachtungsvoll|deine?|eure?|(?:yours )?(?:sincerely|faithfully|truly)|(?:\p{L}+ )?regards|love|atentamente|cordialmente|(?:un )?(?:cordial )?saludos?(?: cordiales)?|un abrazo)\b.{0,30}$""",
    RegexOption.IGNORE_CASE,
)

/** What a document is good for. [OTHER] is everything that cannot be told for sure. */
enum class DocumentKind { RECEIPT, BOOK, RECIPE, LETTER, OTHER }

/** Tells from the text and the [numbers] that are printed on the pages what kind of document it is. */
fun kindOf(markdown: String, numbers: List<Int?>): DocumentKind {
    val lines = plainLines(markdown)
    return when {
        isRecipe(lines) -> DocumentKind.RECIPE
        isReceipt(lines) -> DocumentKind.RECEIPT
        isPartOfBook(numbers) -> DocumentKind.BOOK
        isLetter(lines) -> DocumentKind.LETTER
        else -> DocumentKind.OTHER
    }
}

/** Groceries are weighed on receipts and labels as well, but only recipes measure in spoons or have steps. */
private fun isRecipe(lines: List<String>): Boolean =
    lines.count { INGREDIENT.containsMatchIn(it) } >= MIN_INGREDIENTS &&
        lines.any { SPOONFUL.containsMatchIn(it) || RECIPE_WORD.containsMatchIn(it) }

/** Most pages have a number, and they come from the middle of something long. */
private fun isPartOfBook(numbers: List<Int?>): Boolean {
    val printed = numbers.filterNotNull()
    return printed.size * 2 > numbers.size && printed.max() >= maxOf(MIN_BOOK_NUMBER, numbers.size + 1)
}

private fun isLetter(lines: List<String>): Boolean =
    lines.any { FORMAL_SALUTATION.containsMatchIn(it) } ||
        lines.any { SALUTATION.matches(it) } && lines.any { CLOSING.matches(it) }
