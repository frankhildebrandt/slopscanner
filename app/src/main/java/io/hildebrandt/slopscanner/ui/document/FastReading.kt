package io.hildebrandt.slopscanner.ui.document

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import io.hildebrandt.slopscanner.recognition.PageReading

private const val SWEEP_MS = 1100
private const val MARK_MS = 900
private const val FADE_MS = 500
private const val MARK_ALPHA = 0.4f

/** The height of the light, and how long a line takes to be marked, as shares of the page. */
private const val LIGHT_HEIGHT = 0.18f
private const val MARK_DELAY = 0.12f

/** Where the lines of text are, as shares of the size of the page. */
fun PageReading.linePlaces(): List<Rect> = blocks.flatten().map { line ->
    val (width, height) = size.width.toFloat() to size.height.toFloat()
    Rect(line.left / width, line.words.minOf { it.box.top } / height, line.right / width, line.words.maxOf { it.box.bottom } / height)
}

/** A light that wanders down the photo again and again while its text is being looked for. */
@Composable
fun Modifier.readingLight(): Modifier {
    val transition = rememberInfiniteTransition(label = "reading")
    val position by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(SWEEP_MS, easing = LinearEasing)), label = "light")
    val color = MaterialTheme.colorScheme.tertiary
    return drawWithContent {
        drawContent()
        drawLight(position, color)
    }
}

/** Marks the [lines] of text that have been found one after another, but only once. The marks fade away. */
@Composable
fun Modifier.foundLines(lines: List<Rect>): Modifier {
    var isOver by rememberSaveable { mutableStateOf(false) }
    if (isOver) return this
    val progress = remember { Animatable(0f) }
    val strength = remember { Animatable(1f) }
    val color = MaterialTheme.colorScheme.tertiary
    LaunchedEffect(Unit) {
        progress.animateTo(1f + MARK_DELAY, tween(MARK_MS, easing = LinearEasing))
        strength.animateTo(0f, tween(FADE_MS))
        isOver = true
    }
    return drawWithContent {
        drawContent()
        for (line in lines) {
            val share = ((progress.value - line.top) / MARK_DELAY).coerceIn(0f, 1f)
            drawRect(
                color = color,
                topLeft = Offset(line.left * size.width, line.top * size.height),
                size = Size(line.width * share * size.width, line.height * size.height),
                alpha = MARK_ALPHA * strength.value,
            )
        }
    }
}

private fun ContentDrawScope.drawLight(position: Float, color: Color) {
    val bottom = position * (1 + LIGHT_HEIGHT) * size.height
    val top = bottom - LIGHT_HEIGHT * size.height
    val visible = top.coerceAtLeast(0f)..bottom.coerceAtMost(size.height)
    if (visible.isEmpty()) return
    drawRect(
        brush = Brush.verticalGradient(listOf(Color.Transparent, color.copy(alpha = MARK_ALPHA)), top, bottom),
        topLeft = Offset(0f, visible.start),
        size = Size(size.width, visible.endInclusive - visible.start),
    )
}
