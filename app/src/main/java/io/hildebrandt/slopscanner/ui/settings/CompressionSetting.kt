package io.hildebrandt.slopscanner.ui.settings

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.storage.Settings

/** Lets the user choose between perfect photos and small files. */
@Composable
fun CompressionSetting(settings: Settings) {
    var isOn by remember { mutableStateOf(settings.compressesPhotos) }
    ListItem(
        headlineContent = { Text(stringResource(R.string.compress_photos)) },
        supportingContent = { Text(stringResource(R.string.compress_photos_note)) },
        trailingContent = { Switch(isOn, onCheckedChange = null) },
        modifier = Modifier.toggleable(isOn, role = Role.Switch) {
            settings.compressesPhotos = it
            isOn = it
        },
    )
}
