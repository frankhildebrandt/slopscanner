package io.hildebrandt.slopscanner.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.page.PhotoQuality
import io.hildebrandt.slopscanner.storage.Settings

private val PhotoQuality.label: Int
    @StringRes get() = when (this) {
        PhotoQuality.FULL -> R.string.quality_full
        PhotoQuality.COMPACT -> R.string.quality_compact
    }

private val PhotoQuality.note: Int
    @StringRes get() = when (this) {
        PhotoQuality.FULL -> R.string.quality_full_note
        PhotoQuality.COMPACT -> R.string.quality_compact_note
    }

/** Lets the user choose between good photos and small files. */
@Composable
fun PhotoQualitySetting(settings: Settings) {
    var current by remember { mutableStateOf(settings.photoQuality) }
    Column(Modifier.selectableGroup()) {
        Text(
            stringResource(R.string.save_photos), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall,
        )
        for (quality in PhotoQuality.entries) {
            QualityChoice(quality, isSelected = quality == current) {
                settings.photoQuality = quality
                current = quality
            }
        }
        Text(
            stringResource(R.string.quality_scope), Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun QualityChoice(quality: PhotoQuality, isSelected: Boolean, onSelect: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(quality.label)) },
        supportingContent = { Text(stringResource(quality.note)) },
        leadingContent = { RadioButton(isSelected, onClick = null) },
        modifier = Modifier.selectable(isSelected, role = Role.RadioButton, onClick = onSelect),
    )
}
