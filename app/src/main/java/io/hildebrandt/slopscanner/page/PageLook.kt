package io.hildebrandt.slopscanner.page

/** Shares of the paper color that become pure black and pure white. */
private class Contrast(private val black: Float, private val white: Float) {
    fun apply(share: Float): Float = ((share - black) / (white - black)).coerceIn(0f, 1f)
}

private val natural = Contrast(black = 0f, white = 1f)
private val clear = Contrast(black = 0.08f, white = 0.9f)
private val hard = Contrast(black = 0.55f, white = 0.72f)

/** How the colors of a page are edited. */
enum class PageLook { COLOR, GRAY, BLACK_WHITE, ORIGINAL }

/** Evens out the light and turns the paper white. Photos without paper keep their colors. */
fun Pixels.applyLook(look: PageLook, light: PaperLight?) {
    if (look == PageLook.ORIGINAL) return
    val contrast = when {
        look == PageLook.BLACK_WHITE -> hard
        light == null -> natural
        else -> clear
    }
    val paper = FloatArray(width * CHANNELS.size) { 255f }
    for (y in 0 until height) {
        light?.readRow(y, width, paper)
        for (x in 0 until width) {
            val color = colors[y * width + x]
            val red = color.channel(RED) / paper[x * CHANNELS.size]
            val green = color.channel(GREEN) / paper[x * CHANNELS.size + 1]
            val blue = color.channel(BLUE) / paper[x * CHANNELS.size + 2]
            colors[y * width + x] = if (look == PageLook.COLOR) {
                opaqueColor(contrast.level(red), contrast.level(green), contrast.level(blue))
            } else {
                contrast.level(brightness(red, green, blue)).let { opaqueColor(it, it, it) }
            }
        }
    }
}

private fun Contrast.level(share: Float): Int = (apply(share) * 255 + 0.5f).toInt()
