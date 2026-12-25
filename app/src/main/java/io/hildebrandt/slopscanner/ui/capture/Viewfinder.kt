package io.hildebrandt.slopscanner.ui.capture

import androidx.camera.compose.CameraXViewfinder
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hildebrandt.slopscanner.capture.Hint
import io.hildebrandt.slopscanner.recognition.PageCorners
import io.hildebrandt.slopscanner.ui.addPolygon

private const val SHADE = 0.6f

/** The picture of the camera with the outline of the page. It gets dark while a photo is taken. */
@Composable
fun Viewfinder(viewModel: CaptureViewModel, modifier: Modifier = Modifier) {
    val surface by viewModel.viewfinder.collectAsStateWithLifecycle()
    val shade by animateFloatAsState(if (viewModel.isTaking) SHADE else 0f, label = "shade")
    Box(modifier) {
        surface?.let { CameraXViewfinder(it, Modifier.fillMaxSize()) }
        viewModel.guidance?.corners?.let { PageOutline(it, isGood = viewModel.hint == Hint.HOLD_STILL || viewModel.hint == Hint.NEXT_PAGE) }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = shade)))
    }
}

@Composable
private fun PageOutline(page: PageCorners, isGood: Boolean) {
    val color = if (isGood) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    Canvas(Modifier.fillMaxSize()) {
        val corners = page.corners.map { Offset(it.x.toFloat() * size.width, it.y.toFloat() * size.height) }
        drawPath(Path().apply { addPolygon(corners) }, color, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
    }
}
