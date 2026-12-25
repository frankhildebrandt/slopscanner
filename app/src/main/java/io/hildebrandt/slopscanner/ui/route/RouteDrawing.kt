package io.hildebrandt.slopscanner.ui.route

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.route.RouteState

/** Colors that hardly any map uses for its trails. They do not depend on the theme, because a map does not either. */
private val RouteColor = Color(0xFF0A4DFF)
val GapColor = Color(0xFFD6009A)

private val LINE_WIDTH = 3.dp
private val BORDER_WIDTH = 6.dp
private val DASH = 6.dp
private val TAP_RADIUS = 6.dp

/** Draws the line, or the route once it has been found, and the taps. Everything keeps its size if the photo is enlarged by the [zoom]. */
fun DrawScope.drawRoute(state: RouteState, zoom: Float) {
    val route = state.route
    if (route == null) {
        drawPart(state.line, isKnown = true, zoom)
    } else {
        for (part in route.parts) drawPart(part.line, part.isOnTrail, zoom)
    }
    for (tap in state.taps) {
        drawCircle(Color.White, (TAP_RADIUS.toPx() + LINE_WIDTH.toPx() / 2) / zoom, toOffset(tap))
        drawCircle(RouteColor, TAP_RADIUS.toPx() / zoom, toOffset(tap))
    }
}

private fun DrawScope.drawPart(line: List<Corner>, isKnown: Boolean, zoom: Float) {
    if (line.isEmpty()) return
    val path = Path().apply {
        line.forEachIndexed { index, place -> toOffset(place).let { if (index == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
    }
    fun stroke(width: Float, effect: PathEffect? = null) = Stroke(width / zoom, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect)
    drawPath(path, Color.White.copy(alpha = 0.7f), style = stroke(BORDER_WIDTH.toPx()))
    val dashes = if (isKnown) null else PathEffect.dashPathEffect(floatArrayOf(DASH.toPx() / zoom, DASH.toPx() / zoom))
    drawPath(path, if (isKnown) RouteColor else GapColor, style = stroke(LINE_WIDTH.toPx(), dashes))
}

private fun DrawScope.toOffset(place: Corner) = Offset(place.x.toFloat() * size.width, place.y.toFloat() * size.height)
