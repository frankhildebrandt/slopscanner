package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.Fold
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.session.DocumentPage
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.ui.rememberPhoto

/**
 * The page at [index] as an [image], or the original that image was made from: the scan of a page that is set again,
 * and the photo of a scan. Older scans have no photo. A wide page can be split, because it may show an open book.
 */
@Composable
fun PageView(
    state: DocumentState,
    index: Int,
    image: PageImage,
    suggestFold: suspend (DocumentPage) -> Fold,
    rebuild: suspend (DocumentPage) -> Photo,
    onSplit: (Fold) -> Unit,
) {
    val page = state.pages[index]
    var showsOriginal by rememberSaveable { mutableStateOf(false) }
    var isSplitting by rememberSaveable { mutableStateOf(false) }
    if (isSplitting && state.isIdle) {
        SplitView(
            image = rememberPhoto(page.uncut) ?: return,
            isCorrected = page.isCorrected,
            suggestFold = { suggestFold(page) },
            onSplit = { isSplitting = false; onSplit(it) },
            onCancel = { isSplitting = false },
        )
        return
    }
    val raw = page.raw
    Box(Modifier.fillMaxSize()) {
        when {
            image == PageImage.REBUILT && !showsOriginal -> RebuiltView(page, state.style, rebuild)
            image == PageImage.SCAN && showsOriginal && raw != null ->
                rememberPhoto(raw)?.let { ZoomablePhoto(it, format = null, readingPosition = null, Modifier.fillMaxSize()) }
            else -> CleanPage(state, index, onSplit = { isSplitting = true })
        }
        if (image == PageImage.REBUILT || raw != null) {
            FilledTonalButton({ showsOriginal = !showsOriginal }, Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
                Text(stringResource(if (showsOriginal) image.label else R.string.original))
            }
        }
    }
}

@Composable
private fun CleanPage(state: DocumentState, index: Int, onSplit: () -> Unit) {
    val image = rememberPhoto(state.pages[index].photo) ?: return
    Box(Modifier.fillMaxSize()) {
        ZoomablePhoto(image, state.style.format, state.readingPosition(index), Modifier.fillMaxSize())
        if (state.isIdle && image.width > image.height) {
            FilledTonalButton(onSplit, Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                Text(stringResource(R.string.split_page))
            }
        }
    }
}
