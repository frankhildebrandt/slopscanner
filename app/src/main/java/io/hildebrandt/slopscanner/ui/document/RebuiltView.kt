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
import io.hildebrandt.slopscanner.page.PageStyle
import io.hildebrandt.slopscanner.rebuild.RebuiltPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shows the page as it looks when it is set again, which takes a moment. */
@Composable
fun RebuiltView(page: DocumentPage, style: PageStyle, rebuild: suspend (DocumentPage) -> RebuiltPage) {
    val image by produceState<ImageBitmap?>(null, page, style.look) {
        val rebuilt = rebuild(page)
        value = withContext(Dispatchers.Default) { rebuilt.toBitmap().asImageBitmap() }
    }
    when (val rebuilt = image) {
        null -> Rebuilding()
        else -> ZoomablePhoto(rebuilt, style.format, readingPosition = null, Modifier.fillMaxSize())
    }
}

@Composable
private fun Rebuilding() = Column(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    CircularProgressIndicator()
    Text(stringResource(R.string.rebuilding))
}
