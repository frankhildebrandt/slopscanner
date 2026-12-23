package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.Sheet
import io.hildebrandt.slopscanner.ui.rememberPhoto
import java.io.File

private const val MAX_SCALE = 6f

/** Shows a page on paper of the given [format], which can be moved and enlarged with two fingers. */
@Composable
fun ZoomablePhoto(file: File, format: PageFormat?, modifier: Modifier = Modifier) {
    val image = rememberPhoto(file) ?: return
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
            PhotoOnSheet(image, Sheet.of(format, image.width, image.height))
        }
    }
}

/** Shows the photo in the proportions of its paper, just like it will be exported. */
@Composable
private fun PhotoOnSheet(image: ImageBitmap, sheet: Sheet) {
    Box(
        modifier = Modifier.aspectRatio((sheet.width / sheet.height).toFloat()).background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = image,
            contentDescription = stringResource(R.string.tab_photo),
            modifier = Modifier
                .fillMaxWidth((sheet.photoWidth / sheet.width).toFloat())
                .fillMaxHeight((sheet.photoHeight / sheet.height).toFloat()),
            contentScale = ContentScale.FillBounds,
        )
    }
}
