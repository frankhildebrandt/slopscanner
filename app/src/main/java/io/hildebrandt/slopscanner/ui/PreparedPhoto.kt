package io.hildebrandt.slopscanner.ui

import android.graphics.Matrix
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.page.Preparation

private const val LOOK_MS = 250
private const val STRETCH_MS = 650
private val LINE_WIDTH = 3.dp

/** Shows a photo. If a page is being cut out of it, that is outlined first and then stretched to its true shape. */
@Composable
fun PreparedPhoto(preparation: Preparation, modifier: Modifier = Modifier) {
    val stretch = remember { Animatable(0f) }
    val color = MaterialTheme.colorScheme.tertiary
    LaunchedEffect(Unit) { stretch.animateTo(1f, tween(STRETCH_MS, delayMillis = LOOK_MS)) }
    Canvas(modifier) {
        val image = Size(preparation.image.width.toFloat(), preparation.image.height.toFloat())
        val whole = Rect(Offset.Zero, image)
        val outline = preparation.outline?.corners?.map { Offset(it.x.toFloat(), it.y.toFloat()) }
        if (outline == null) {
            drawPhoto(preparation, whole.corners(), size.fit(image).corners(), alpha = 1f)
            return@Canvas
        }
        val scale = size.fit(image).width / image.width
        val start = outline.map { size.fit(image).topLeft + it * scale }
        val page = Size((outline[1] - outline[0]).getDistance(), (outline[3] - outline[0]).getDistance())
        val now = start.zip(size.fit(page).corners()) { from, to -> lerp(from, to, stretch.value) }
        val shape = Path().apply { addPolygon(now) }
        drawPhoto(preparation, outline, now, alpha = 1 - stretch.value)
        clipPath(shape) { drawPhoto(preparation, outline, now, alpha = 1f) }
        drawPath(shape, color, alpha = 1 - stretch.value, style = Stroke(LINE_WIDTH.toPx()))
    }
}

/** Draws the photo so that the points [from] come to lie on [to]. */
private fun DrawScope.drawPhoto(preparation: Preparation, from: List<Offset>, to: List<Offset>, alpha: Float) {
    val matrix = Matrix().apply { setPolyToPoly(from.toFloats(), 0, to.toFloats(), 0, from.size) }
    val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply { this.alpha = (alpha * 255).toInt() }
    drawIntoCanvas { it.nativeCanvas.drawBitmap(preparation.image, matrix, paint) }
}

private fun List<Offset>.toFloats(): FloatArray = flatMap { listOf(it.x, it.y) }.toFloatArray()

private fun Rect.corners(): List<Offset> = listOf(topLeft, topRight, bottomRight, bottomLeft)

/** The largest place for something of the shape of [content], in the middle. */
private fun Size.fit(content: Size): Rect {
    val scale = minOf(width / content.width, height / content.height)
    val size = content * scale
    return Rect(Offset((width - size.width) / 2, (height - size.height) / 2), size)
}

private fun Path.addPolygon(points: List<Offset>) {
    points.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
    close()
}
