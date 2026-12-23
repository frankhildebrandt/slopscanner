package io.hildebrandt.slopscanner.page

/**
 * Common paper and book sizes in Europe in millimeters. [title] is the same in every language and null for
 * a book, which is known by its size. The higher the [rarity], the better a page has to match.
 */
enum class PageFormat(val width: Int, val height: Int, val title: String?, val rarity: Double) {
    A3(297, 420, "A3", 2.5),
    A4(210, 297, "A4", 0.0),
    A5(148, 210, "A5", 1.0),
    A6(105, 148, "A6", 2.0),
    B5(176, 250, "B5", 3.0),
    DL(99, 210, "DL", 2.0),
    LETTER(216, 279, "Letter", 2.0),
    LEGAL(216, 356, "Legal", 3.0),
    BOOK_110(110, 178, null, 2.0),
    BOOK_125(125, 190, null, 2.0),
    BOOK_129(129, 198, null, 2.5),
    BOOK_135(135, 215, null, 2.0),
    BOOK_155(155, 220, null, 2.5),
    BOOK_156(156, 234, null, 2.5),
    BOOK_160(160, 240, null, 2.5),
    BOOK_170(170, 240, null, 2.0);

    val ratio: Double get() = height.toDouble() / width
}
