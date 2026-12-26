package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.recognition.PageCorners
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

typealias Paint = Triple<Int, Int, Int>

val WHITE_WALL = Paint(222, 218, 208)
val CHALK = Paint(214, 214, 206)
val YELLOW_CHALK = Paint(222, 210, 120)
val GREEN_BOARD = Paint(48, 82, 66)
val BLACK_BOARD = Paint(52, 52, 55)
val WHITEBOARD = Paint(232, 234, 236)
val ALUMINIUM = Paint(140, 142, 146)

private const val NOISE = 5
private const val LINES = 7
private const val WORD = 0.13

/**
 * A photo of a board on a wall, taken from one side, with handwriting in the colors of the [pens]. The [corners] are shares
 * of the width and the height. The [frame] around the board is as wide as this share of it.
 */
class PaintedBoard(
    private val board: Paint, private val pens: List<Paint>, private val frame: Double = 0.012, private val frameColor: Paint = ALUMINIUM,
    private val wall: Paint = WHITE_WALL,
    private val corners: List<Corner> = listOf(Corner(.12, .16), Corner(.9, .1), Corner(.92, .86), Corner(.1, .8)),
    private val dust: Double = 0.0, private val fading: Double = 0.2,
) {
    fun corners(width: Int, height: Int) = PageCorners(corners.map { Corner(it.x * width, it.y * height) })

    fun photograph(width: Int, height: Int): Pixels {
        val random = Random(1)
        val outline = corners(width, height)
        return Pixels(width, height, IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            val samples = List(4) { colorAt(outline.placeOf(x + it % 2 * 0.5, y + it / 2 * 0.5)) }
            val light = 1 - fading * x / width - fading / 2 * y / height
            fun level(channel: (Paint) -> Int) =
                (samples.sumOf(channel) / 4.0 * light + random.nextInt(-NOISE, NOISE + 1)).toInt().coerceIn(0, 255)
            opaqueColor(level { it.first }, level { it.second }, level { it.third })
        })
    }

    /** The color at a place, given as shares of the width and the height of the board. */
    private fun colorAt(place: Corner): Paint {
        val (x, y) = place
        val outside = maxOf(-x, x - 1, -y, y - 1)
        return when {
            outside > frame -> wall
            outside > 0 -> frameColor
            else -> penAt(x, y)?.let { pens[it % pens.size] } ?: board.dusty(x, y)
        }
    }

    /** What a sponge leaves behind. */
    private fun Paint.dusty(x: Double, y: Double): Paint {
        val share = dust * (0.5 + 0.5 * sin(9 * x + 5 * sin(4 * y)))
        fun mix(own: Int, chalk: Int) = (own + (chalk - own) * share).toInt()
        return Paint(mix(first, CHALK.first), mix(second, CHALK.second), mix(third, CHALK.third))
    }

    /** The number of the line whose writing covers a place. */
    private fun penAt(x: Double, y: Double): Int? {
        if (x !in 0.06..0.9) return null
        val line = ((y - 0.08) / 0.12).toInt()
        val word = x / WORD
        if (line !in 0 until LINES || y < 0.08 || word % 1 > 0.8 || (word.toInt() + line * 3) % 5 == 4) return null
        val middle = 0.08 + 0.12 * line + 0.05
        val wave = 0.025 * sin(160 * x + line) * (0.6 + 0.4 * sin(47 * x + 3 * line))
        return line.takeIf { abs(y - middle - wave) < 0.0055 }
    }
}

/** Where a point of the photo is on the page, as shares of its width and its height. */
private fun PageCorners.placeOf(x: Double, y: Double): Corner {
    val (a, b, c, d) = corners
    val sum = a - b + c - d
    val right = b - c
    val left = d - c
    val scale = right.x * left.y - right.y * left.x
    val g = (sum.x * left.y - sum.y * left.x) / scale
    val h = (right.x * sum.y - right.y * sum.x) / scale
    val across = b - a + b * g
    val down = d - a + d * h
    val first = Corner(across.x - x * g, across.y - y * g)
    val second = Corner(down.x - x * h, down.y - y * h)
    val target = Corner(x - a.x, y - a.y)
    val size = first.x * second.y - first.y * second.x
    return Corner((target.x * second.y - target.y * second.x) / size, (first.x * target.y - first.y * target.x) / size)
}
