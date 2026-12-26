package io.hildebrandt.slopscanner.page

/** Shares of the paper color that become pure black and pure white. */
private class Contrast(private val black: Float, private val white: Float) {
    fun level(share: Float): Int = (((share - black) / (white - black)).coerceIn(0f, 1f) * 255 + 0.5f).toInt()
}

/** A pale box is hardly darker than paper and must stay visible. */
private const val WHITE = 0.94f

private val natural = Contrast(black = 0f, white = 1f)
private val soft = Contrast(black = 0.03f, WHITE)
private val hard = Contrast(black = 0.55f, white = 0.72f)

/** Pale print becomes stronger, but not as dark as real black. */
private fun clear(ink: Float) = Contrast(black = (ink - 0.2f).coerceIn(0.08f, 0.5f), WHITE)

/** A stroke whose channels differ by this share of the paper is not meant to be black. */
private const val COLORED = 0.33f

/** How the colors of a page are edited. */
enum class PageLook { COLOR, GRAY, BLACK_WHITE, ORIGINAL }

/**
 * Edits a page in the light that its paper is in. A blackboard becomes white paper with dark writing, which can be read and
 * printed like any other page.
 */
fun Pixels.applyLook(look: PageLook) {
    if (look == PageLook.ORIGINAL) return
    if (isDarkBoard()) swapLight()
    applyLook(look, PaperLight.measureWhite(this))
}

/**
 * Evens out the light, turns the paper white and the writing dark. Photos on the page are treated more gently, and a page
 * without paper keeps its colors.
 */
fun Pixels.applyLook(look: PageLook, light: PaperLight?) {
    if (look == PageLook.ORIGINAL) return
    val retouch = Retouch(this, look, light)
    parallelRows(height, retouch::apply)
}

private class Retouch(private val page: Pixels, private val look: PageLook, private val light: PaperLight?) {
    private val shares = light?.let(page::toPaperShares)
    private val strokes = shares?.let(::Strokes)
    private val photos = shares?.let { light?.findPhotos(it) }
    private val contrast = when {
        look == PageLook.BLACK_WHITE -> hard
        strokes == null -> natural
        else -> clear(strokes.ink)
    }
    private val photoContrast = if (look == PageLook.BLACK_WHITE) hard else soft

    fun apply(rows: IntRange) {
        val paper = FloatArray(page.width * CHANNELS.size) { 255f }
        for (y in rows) {
            light?.readRow(y, page.width, paper)
            for (x in 0 until page.width) {
                val index = y * page.width + x
                val color = page.colors[index]
                val red = color.channel(RED) / paper[x * CHANNELS.size]
                val green = color.channel(GREEN) / paper[x * CHANNELS.size + 1]
                val blue = color.channel(BLUE) / paper[x * CHANNELS.size + 2]
                val isPhoto = photos != null && photos.contains(x, y)
                val stroke = if (isPhoto || strokes == null) 1f else strokes.factorAt(index)
                page.colors[index] = colorOf(red, green, blue, stroke, if (isPhoto) photoContrast else contrast)
            }
        }
    }

    private fun colorOf(red: Float, green: Float, blue: Float, stroke: Float, contrast: Contrast): Int {
        if (look != PageLook.COLOR) return contrast.level(stroke * brightness(red, green, blue)).let { opaqueColor(it, it, it) }
        val factor = stroke.weakenedBy(maxOf(red, green, blue) - minOf(red, green, blue))
        return opaqueColor(contrast.level(factor * red), contrast.level(factor * green), contrast.level(factor * blue))
    }

    /** The more [color] a stroke has, the less it is darkened, so that a red line does not turn black. */
    private fun Float.weakenedBy(color: Float): Float = 1 - (1 - this) * (1 - color / COLORED).coerceAtLeast(0f)
}
