package io.hildebrandt.slopscanner.ui

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.PreparationStep
import io.hildebrandt.slopscanner.storage.ImportProgress

/** Shows how a photo is turned into a clean page: where the page was found, how it is straightened and the result. */
@Composable
fun ImportView(progress: ImportProgress, modifier: Modifier = Modifier) {
    val preparation = progress.preparation
    val share = (progress.photo + (preparation.step.ordinal + 1f) / PreparationStep.entries.size) / progress.photoCount
    Column(modifier.keepScreenOn().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(messageOf(progress), style = MaterialTheme.typography.labelLarge)
        LinearProgressIndicator(progress = { share }, Modifier.fillMaxWidth())
        Crossfade(preparation, Modifier.weight(1f), label = "preparation") { PreparedPhoto(it, Modifier.fillMaxSize()) }
    }
}

@Composable
private fun messageOf(progress: ImportProgress): String {
    val step = stringResource(progress.preparation.step.message)
    return if (progress.photoCount == 1) step
    else step + " · " + stringResource(R.string.photo_of, progress.photo + 1, progress.photoCount)
}

@get:StringRes
private val PreparationStep.message: Int
    get() = when (this) {
        PreparationStep.SEARCHING -> R.string.step_searching
        PreparationStep.CUTTING -> R.string.step_cutting
        PreparationStep.FLATTENING -> R.string.step_flattening
        PreparationStep.DONE -> R.string.step_done
    }
