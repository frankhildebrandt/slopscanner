package io.hildebrandt.slopscanner.ui.document

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import io.hildebrandt.slopscanner.session.DocumentPage
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.ui.rememberPhoto

/** The clean page or the photo it was made from. */
private enum class Version(@StringRes val label: Int) { SCAN(R.string.version_scan), RAW(R.string.version_raw) }

/** The page at [index] as an image. A wide one can be split, because it may show an open book. */
@Composable
fun PagePhoto(
    state: DocumentState,
    index: Int,
    suggestFold: suspend (DocumentPage) -> Fold,
    onSplit: (Fold) -> Unit,
) {
    val page = state.pages[index]
    var version by rememberSaveable { mutableStateOf(Version.SCAN) }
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
    Column(Modifier.fillMaxSize()) {
        val raw = page.raw
        if (raw != null) VersionSwitch(version, onVersion = { version = it })
        if (raw != null && version == Version.RAW) {
            rememberPhoto(raw)?.let { ZoomablePhoto(it, format = null, readingPosition = null, Modifier.fillMaxSize()) }
        } else {
            CleanPage(state, index, onSplit = { isSplitting = true })
        }
    }
}

@Composable
private fun VersionSwitch(version: Version, onVersion: (Version) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        for (choice in Version.entries) {
            SegmentedButton(
                selected = choice == version,
                onClick = { onVersion(choice) },
                shape = SegmentedButtonDefaults.itemShape(choice.ordinal, Version.entries.size),
            ) { Text(stringResource(choice.label)) }
        }
    }
}

@Composable
private fun CleanPage(state: DocumentState, index: Int, onSplit: () -> Unit) {
    val image = rememberPhoto(state.pages[index].photo) ?: return
    Box(Modifier.fillMaxSize()) {
        ZoomablePhoto(image, state.style.format, state.readingPosition(index), Modifier.fillMaxSize())
        if (state.isIdle && image.width > image.height) {
            FilledTonalButton(onSplit, Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
                Text(stringResource(R.string.split_page))
            }
        }
    }
}
