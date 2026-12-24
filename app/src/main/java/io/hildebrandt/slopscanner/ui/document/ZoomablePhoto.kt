package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.page.PageFormat

private const val MAX_SCALE = 6f

/** Shows a page on paper of the given [format], which can be moved and enlarged with two fingers. */
@Composable
fun ZoomablePhoto(image: ImageBitmap, format: PageFormat?, readingPosition: Float?, modifier: Modifier = Modifier) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(modifier.clipToBounds().background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        val transformation = rememberTransformableState { zoom, pan, _ ->
            scale = (scale * zoom).coerceIn(1f, MAX_SCALE)
            val maxX = constraints.maxWidth * (scale - 1) / 2
            val maxY = constraints.maxHeight * (scale - 1) / 2
            val moved = offset + pan
            offset = Offset(moved.x.coerceIn(-maxX, maxX), moved.y.coerceIn(-maxY, maxY))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .transformable(transformation)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            PhotoOnSheet(image, format, photoModifier = Modifier.readingLine(readingPosition))
        }
    }
}
