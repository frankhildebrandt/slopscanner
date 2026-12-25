package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.PageLook
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.session.DocumentPage

/** Shows the page as it looks when it is set again, which takes a moment. */
@Composable
fun RebuiltView(page: DocumentPage, style: PageStyle, rebuild: suspend (DocumentPage) -> Photo) {
    when (val rebuilt = rememberRebuilt(page, style.look, rebuild)) {
        null -> Rebuilding(Modifier.fillMaxSize())
        else -> ZoomablePhoto(rebuilt, style.format, readingPosition = null, Modifier.fillMaxSize())
    }
}

/** Null until the page has been set again. */
@Composable
fun rememberRebuilt(page: DocumentPage, look: PageLook, rebuild: suspend (DocumentPage) -> Photo): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, page, look) { value = rebuild(page).asImageBitmap() }
    return image
}

@Composable
fun Rebuilding(modifier: Modifier = Modifier) = Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    CircularProgressIndicator()
    Text(stringResource(R.string.rebuilding))
}
