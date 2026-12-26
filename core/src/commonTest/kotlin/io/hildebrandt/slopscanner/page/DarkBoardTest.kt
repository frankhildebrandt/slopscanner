package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val WIDTH = 400
private const val HEIGHT = 300

/** The whole photo shows nothing but the board. */
private val CROPPED = listOf(Corner(0.0, 0.0), Corner(1.0, 0.0), Corner(1.0, 1.0), Corner(0.0, 1.0))

class DarkBoardTest {
    @Test
    fun `chalk on any board becomes dark on white`() = listOf(GREEN_BOARD, BLACK_BOARD, Paint(40, 55, 85)).forEach { board ->
        val original = photograph(board, CHALK, dust = 0.1)
        val page = original.edited(PageLook.COLOR)
        val (chalk, bare) = page.colors.indices.partition { original.colors[it].brightness() > 150 }
        assertTrue(chalk.map { page.colors[it].brightness() }.average() < 70)
        assertTrue(bare.count { page.colors[it].channel(GREEN) > 235 } > 0.95 * bare.size)
    }

    @Test
    fun `yellow chalk stays yellow`() {
        val original = photograph(GREEN_BOARD, YELLOW_CHALK)
        val page = original.edited(PageLook.COLOR)
        val chalk = page.colors.filterIndexed { index, _ -> original.colors[index].brightness() > 150 }
        assertTrue(chalk.count { it.channel(RED) > it.channel(BLUE) + 60 && it.channel(GREEN) > it.channel(BLUE) + 40 } > 0.9 * chalk.size)
    }

    @Test
    fun `an unedited board stays dark`() {
        val board = photograph(GREEN_BOARD, CHALK)
        assertContentEquals(board.colors, board.edited(PageLook.ORIGINAL).colors)
    }

    @Test
    fun `swapping the light twice changes nothing`() {
        val board = photograph(GREEN_BOARD, YELLOW_CHALK, dust = 0.2)
        assertContentEquals(board.colors, board.withLightSwapped().withLightSwapped().colors)
    }

    @Test
    fun `paper is no board even in a dark shadow`() = listOf(1.0, 0.45).forEach { light ->
        fun dimmed(level: Int) = (level * light).toInt().let { Paint(it, it, it) }
        assertFalse(photograph(dimmed(235), dimmed(40)).isDarkBoard())
    }

    @Test
    fun `a red cover with a white title keeps its color`() = assertFalse(photograph(Paint(120, 20, 30), CHALK).isDarkBoard())

    @Test
    fun `a dark photo of something bright is no board`() = assertFalse(
        Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
            val level = if (index % WIDTH in 125..275 && index / WIDTH in 75..225) 120 + index % WIDTH % 100 else 30
            opaqueColor(level, level, level)
        }).isDarkBoard(),
    )

    private fun photograph(board: Paint, pen: Paint, dust: Double = 0.0) =
        PaintedBoard(board, listOf(pen), corners = CROPPED, dust = dust).photograph(WIDTH, HEIGHT)

    private fun Pixels.edited(look: PageLook) = Pixels(width, height, colors.copyOf()).also { it.applyLook(look) }
}
