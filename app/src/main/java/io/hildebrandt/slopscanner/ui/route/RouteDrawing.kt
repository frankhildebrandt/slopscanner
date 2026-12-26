package io.hildebrandt.slopscanner.ui.route

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.route.RouteState
import io.hildebrandt.slopscanner.route.TrailInfo

/** Colors that hardly any map uses for its trails. They do not depend on the theme, because a map does not either. */
private val RouteColor = Color(0xFF0A4DFF)
val GapColor = Color(0xFFD6009A)
private val AnchorColor = Color(0xFF5927AA)
private val PendingColor = Color(0xFF333333)
internal val TrailInfo.warningColor: Color get() = if (access != null) Color(0xFFBD102C) else Color(0xFFAB4600)

private val LINE_WIDTH = 3.dp
private val BORDER_WIDTH = 6.dp
private val DASH = 6.dp
private val TAP_RADIUS = 6.dp
private val GAP_RADIUS = 10.dp

/** Draws the line, or the route once it has been found, and the taps. Everything keeps its size if the photo is enlarged by the [zoom]. */
fun DrawScope.drawRoute(state: RouteState, zoom: Float) {
    val route = state.route
    if (route == null) {
        drawPart(state.line, RouteColor, zoom)
    } else {
        for (part in route.parts) {
            when {
                part.info.needsWarning -> drawPart(part.line, part.info.warningColor, zoom, dashed = part.info.access != null)
                !part.isOnTrail -> drawPart(part.line, GapColor, zoom, dashed = true)
                else -> drawPart(part.line, RouteColor, zoom)
            }
        }
    }
    val draft = state.calibration
    if (draft != null) {
        val paint = pinPaint(zoom)
        draft.anchors.forEachIndexed { index, anchor -> drawPin(anchor.photo, index + 1, AnchorColor, zoom, paint) }
        draft.pending?.let { drawPin(it, draft.pendingNumber, PendingColor, zoom, paint) }
        return
    }
    for (tap in state.taps) {
        drawCircle(Color.White, (TAP_RADIUS.toPx() + LINE_WIDTH.toPx() / 2) / zoom, toOffset(tap))
        drawCircle(RouteColor, TAP_RADIUS.toPx() / zoom, toOffset(tap))
    }
    // At a bridge the two levels may be directly above each other. A dash alone would be invisible.
    for (gap in route?.gaps.orEmpty()) {
        val start = toOffset(gap.line.firstOrNull() ?: continue)
        drawCircle(Color.White, GAP_RADIUS.toPx() / zoom, start, style = Stroke(BORDER_WIDTH.toPx() / zoom))
        drawCircle(GapColor, GAP_RADIUS.toPx() / zoom, start, style = Stroke(LINE_WIDTH.toPx() / zoom))
    }
    if (route != null && route.report.hasWarnings) {
        val paint = pinPaint(zoom)
        for (section in route.report.sections) {
            drawPin(section.start ?: continue, section.number, section.info.warningColor, zoom, paint, side = section.isPoint)
        }
    }
}

private fun DrawScope.drawPart(line: List<Corner>, color: Color, zoom: Float, dashed: Boolean = false) {
    if (line.isEmpty()) return
    val path = Path().apply {
        line.forEachIndexed { index, place -> toOffset(place).let { if (index == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
    }
    fun stroke(width: Float, effect: PathEffect? = null) = Stroke(width / zoom, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect)
    drawPath(path, Color.White.copy(alpha = 0.7f), style = stroke(BORDER_WIDTH.toPx()))
    val dashes = if (dashed) PathEffect.dashPathEffect(floatArrayOf(DASH.toPx() / zoom, DASH.toPx() / zoom)) else null
    drawPath(path, color, style = stroke(LINE_WIDTH.toPx(), dashes))
}

private fun DrawScope.pinPaint(zoom: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.White.toArgb()
    textAlign = Paint.Align.CENTER
    typeface = Typeface.DEFAULT_BOLD
    textSize = 13.sp.toPx().coerceAtMost(18.dp.toPx()) / zoom
}

/** Leave the exact spot visible below the number, reversing the pin at the upper edge of the photo. */
private fun DrawScope.drawPin(place: Corner, number: Int, color: Color, zoom: Float, paint: Paint, side: Boolean = false) {
    val spot = toOffset(place)
    val text = number.toString()
    val radius = maxOf(11.dp.toPx() / zoom, paint.measureText(text) / 2 + 4.dp.toPx() / zoom, paint.textSize * 0.8f)
    val distance = radius + 9.dp.toPx() / zoom
    // A gate may coincide with the start of the next marked section. Put its number to the side.
    val label = if (side) spot.copy(x = spot.x + if (spot.x < size.width / 2) distance else -distance)
        else spot.copy(y = spot.y + if (spot.y < radius + distance) distance else -distance)
    val edge = 2.dp.toPx() / zoom
    drawLine(Color.White, spot, label, edge * 3)
    drawCircle(Color.White, edge * 2.5f, spot)
    drawCircle(Color.White, radius + edge, label)
    drawLine(color, spot, label, edge)
    drawCircle(color, edge * 1.5f, spot)
    drawCircle(color, radius, label)
    drawIntoCanvas { it.nativeCanvas.drawText(text, label.x, label.y - (paint.ascent() + paint.descent()) / 2, paint) }
}

private fun DrawScope.toOffset(place: Corner) = Offset(place.x.toFloat() * size.width, place.y.toFloat() * size.height)
