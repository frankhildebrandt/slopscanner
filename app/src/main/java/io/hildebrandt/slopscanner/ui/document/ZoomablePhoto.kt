package io.hildebrandt.slopscanner.ui.document

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.hildebrandt.slopscanner.page.PageFormat
import kotlinx.coroutines.launch

private const val DOUBLE_TAP_SCALE = 2.5f

/**
 * Shows a page on paper of the given [format]. It can be enlarged with two fingers or by tapping twice. A page
 * that is not enlarged leaves swiping to its surroundings.
 */
@Composable
fun ZoomablePhoto(image: ImageBitmap, format: PageFormat?, readingPosition: Float?, modifier: Modifier = Modifier) {
    val zoom = remember { Zoom() }
    val scope = rememberCoroutineScope()
    val transformation = rememberTransformableState { center, factor, pan, _ -> zoom.change(center, factor, pan) }

    Box(
        modifier = modifier
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .onSizeChanged { zoom.size = it.toSize() }
            .pointerInput(zoom) {
                detectTapGestures(onDoubleTap = { place -> scope.launch { zoom.toggle(place) } })
            }
            .transformable(transformation, canPan = { zoom.isEnlarged })
            .graphicsLayer {
                scaleX = zoom.scale
                scaleY = zoom.scale
                translationX = zoom.offset.x
                translationY = zoom.offset.y
            }
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        PhotoOnSheet(image, format, photoModifier = Modifier.readingLine(readingPosition))
    }
}

/** Enlarges the [place] that has been tapped or shows the whole page again. */
private suspend fun Zoom.toggle(place: Offset) {
    val target = if (isEnlarged) 1f else DOUBLE_TAP_SCALE
    animate(scale, target) { value, _ -> change(place, value / scale, Offset.Zero) }
}
