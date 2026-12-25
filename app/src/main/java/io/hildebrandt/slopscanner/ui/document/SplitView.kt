package io.hildebrandt.slopscanner.ui.document

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.Fold
import io.hildebrandt.slopscanner.ui.ConfirmDialog

private val FoldSaver = listSaver<Fold?, Float>(
    save = { fold -> fold?.let { listOf(it.top, it.bottom) }.orEmpty() },
    restore = { (top, bottom) -> Fold(top, bottom) },
)

/**
 * Lets the user lay a line onto the fold of an open book, starting with a suggestion, and split it there. Asks first
 * if the text of the page [isCorrected], because that will be lost.
 */
@Composable
fun SplitView(
    image: ImageBitmap,
    isCorrected: Boolean,
    suggestFold: suspend () -> Fold,
    onSplit: (Fold) -> Unit,
    onCancel: () -> Unit,
) {
    var choice by rememberSaveable(stateSaver = FoldSaver) { mutableStateOf<Fold?>(null) }
    var isAsking by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (choice == null) choice = suggestFold() }
    BackHandler(onBack = onCancel)
    val fold = choice ?: return
    if (isAsking) {
        ConfirmDialog(
            title = R.string.split_page_title,
            description = R.string.corrections_lost,
            action = R.string.split_here,
            onConfirm = { onSplit(fold) },
            onDismiss = { isAsking = false },
        )
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        FoldPicker(image, fold, onChange = { choice = it })
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onCancel, Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
            Button(onClick = { if (isCorrected) isAsking = true else onSplit(fold) }, Modifier.weight(1f)) {
                Text(stringResource(R.string.split_here))
            }
        }
    }
}
