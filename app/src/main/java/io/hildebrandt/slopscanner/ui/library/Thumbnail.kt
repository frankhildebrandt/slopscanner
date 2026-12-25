package io.hildebrandt.slopscanner.ui.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.ui.rememberPhoto
import okio.Path

/** Shows the top of the page, because a letterhead or a heading tells documents apart best. */
@Composable
fun Thumbnail(photo: Path, sampleSize: Int, modifier: Modifier) {
    val image = rememberPhoto(photo, sampleSize)
    Box(
        modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
    ) {
        image?.let { Image(it, contentDescription = null, Modifier.fillMaxSize(), Alignment.TopCenter, ContentScale.Crop) }
    }
}
