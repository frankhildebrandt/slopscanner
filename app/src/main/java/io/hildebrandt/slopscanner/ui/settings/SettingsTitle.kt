package io.hildebrandt.slopscanner.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Stands above a group of settings. */
@Composable
fun SettingsTitle(@StringRes title: Int) = Text(
    stringResource(title), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall,
)
