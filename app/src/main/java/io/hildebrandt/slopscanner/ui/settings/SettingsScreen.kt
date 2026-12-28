package io.hildebrandt.slopscanner.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.route.OfflineMaps
import io.hildebrandt.slopscanner.storage.PhotoCompressor
import io.hildebrandt.slopscanner.storage.Settings
import io.hildebrandt.slopscanner.ui.IconAction

/** What applies to the whole app and not just to one scan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settings: Settings, compressor: PhotoCompressor, maps: OfflineMaps, onClose: () -> Unit) {
    var showsMaps by rememberSaveable { mutableStateOf(false) }
    if (showsMaps) {
        MapsScreen(maps, onClose = { showsMaps = false })
        return
    }
    BackHandler(onBack = onClose)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = { IconAction(R.drawable.ic_arrow_back, R.string.back, onClick = onClose) },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            CompressionSetting(settings)
            HorizontalDivider()
            StorageSetting(compressor)
            HorizontalDivider()
            ListItem(
                headlineContent = { Text(stringResource(R.string.offline_maps)) },
                supportingContent = { Text(stringResource(R.string.offline_maps_use)) },
                leadingContent = { Icon(painterResource(R.drawable.ic_route), contentDescription = null) },
                trailingContent = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
                modifier = Modifier.clickable { showsMaps = true },
            )
            LanguageSetting()
        }
    }
}
