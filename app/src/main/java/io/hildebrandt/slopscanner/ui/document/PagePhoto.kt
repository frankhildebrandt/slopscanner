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
import io.hildebrandt.slopscanner.ui.rememberPhoto

/** The photo of the page at [index]. A wide one can be split, because it may show an open book. */
@Composable
fun PagePhoto(state: DocumentState, index: Int, onSplit: (fold: Float) -> Unit) {
    val image = rememberPhoto(state.pages[index].photo) ?: return
    var isSplitting by rememberSaveable { mutableStateOf(false) }
    if (isSplitting && state.isIdle) {
        SplitView(image, onSplit = { isSplitting = false; onSplit(it) }, onCancel = { isSplitting = false })
        return
    }
    Box(Modifier.fillMaxSize()) {
        ZoomablePhoto(image, state.style.format, state.readingPosition(index), Modifier.fillMaxSize())
        if (state.isIdle && image.width > image.height) {
            FilledTonalButton(onClick = { isSplitting = true }, Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
                Text(stringResource(R.string.split_page))
            }
        }
    }
}
