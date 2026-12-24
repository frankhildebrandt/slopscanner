package io.hildebrandt.slopscanner.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.recognition.PageCorners
import io.hildebrandt.slopscanner.page.Preparation

private const val LOOK_MS = 200
private const val MOVE_MS = 700
private val LINE_WIDTH = 3.dp

/** Shows a photo and what is being done to it: how a page is cut out, smoothed or cleaned. */
@Composable
fun PreparedPhoto(preparation: Preparation, modifier: Modifier = Modifier) {
    val motion = remember { Animatable(0f) }
    val color = MaterialTheme.colorScheme.tertiary
    LaunchedEffect(Unit) { motion.animateTo(1f, tween(MOVE_MS, delayMillis = LOOK_MS)) }
    Canvas(modifier.clipToBounds()) {
        val image = preparation.image
        val outline = preparation.outline
        val shifts = preparation.shifts
        val result = preparation.result
        when {
            outline != null -> drawCutOut(image, outline, motion.value, color)
            shifts != null -> drawSmoothing(image, shifts, motion.value, color)
            result != null -> drawCleaning(image, result, motion.value, color)
            else -> drawPhoto(image)
        }
    }
}

/** Outlines a page in the [photo] first and then stretches it to its true shape. */
private fun DrawScope.drawCutOut(photo: Bitmap, corners: PageCorners, share: Float, color: Color) {
    val outline = corners.corners.map { Offset(it.x.toFloat(), it.y.toFloat()) }
    val place = size.fit(photo.size)
    val start = outline.map { place.topLeft + it * (place.width / photo.width) }
    val page = Size((outline[1] - outline[0]).getDistance(), (outline[3] - outline[0]).getDistance())
    val now = start.zip(size.fit(page).corners) { from, to -> from + (to - from) * share }
    val shape = Path().apply { addPolygon(now) }
    drawPhoto(photo, outline, now, alpha = 1 - share)
    clipPath(shape) { drawPhoto(photo, outline, now) }
    drawPath(shape, color, alpha = 1 - share, style = Stroke(LINE_WIDTH.toPx()))
}

/** Lets a line wander down the [photo], above which it already looks like the [result]. */
private fun DrawScope.drawCleaning(photo: Bitmap, result: Bitmap, share: Float, color: Color) {
    val place = size.fit(photo.size)
    val y = place.top + place.height * share
    drawPhoto(photo)
    clipRect(bottom = y) { drawPhoto(result) }
    if (share < 1) drawLine(color, Offset(place.left, y), Offset(place.right, y), LINE_WIDTH.toPx())
}
