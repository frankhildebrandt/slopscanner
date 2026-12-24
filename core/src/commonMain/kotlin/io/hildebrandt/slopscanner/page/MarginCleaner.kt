package io.hildebrandt.slopscanner.page

/** The blurred transition between table and paper. */
private const val TRANSITION = 4

/** Paints over what is left of the table at the edges of a page. */
fun Pixels.cleanMargins(light: PaperLight) {
    val page = LitPage(this, light)
    for (side in Side.entries) {
        for (position in 0 until if (side == Side.TOP || side == Side.BOTTOM) width else height) {
            val depth = page.tableDepth(side, position)
            if (depth > 0) page.paint(side, position, depth + TRANSITION)
        }
    }
}
