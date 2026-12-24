package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.Sheet

/**
 * Shows the photo on paper of the given [format], just like it will be exported. While it is being read, a
 * line marks the [readingPosition].
 */
@Composable
fun PhotoOnSheet(image: ImageBitmap, format: PageFormat?, modifier: Modifier = Modifier, readingPosition: Float? = null) {
    val sheet = Sheet.of(format, image.width, image.height)
    Box(
        modifier = modifier.aspectRatio((sheet.width / sheet.height).toFloat()).background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = image,
            contentDescription = stringResource(R.string.tab_photo),
            modifier = Modifier
                .fillMaxWidth((sheet.photoWidth / sheet.width).toFloat())
                .fillMaxHeight((sheet.photoHeight / sheet.height).toFloat())
                .then(readingPosition?.let { Modifier.readingLine(it) } ?: Modifier),
            contentScale = ContentScale.FillBounds,
        )
    }
}
