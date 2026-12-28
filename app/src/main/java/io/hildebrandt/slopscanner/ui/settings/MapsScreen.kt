package io.hildebrandt.slopscanner.ui.settings

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.route.OfflineMap
import io.hildebrandt.slopscanner.route.OfflineMaps
import io.hildebrandt.slopscanner.ui.IconAction
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Lets the user download the areas in which routes are found without a network. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapsScreen(maps: OfflineMaps, onClose: () -> Unit) {
    val state by maps.state.collectAsStateWithLifecycle()
    val (states, countries) = state.partition { it.area.isInGermany }
    LaunchedEffect(maps) { maps.refresh() }
    BackHandler(onBack = onClose)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.offline_maps)) },
                navigationIcon = { IconAction(R.drawable.ic_arrow_back, R.string.back, onClick = onClose) },
            )
        },
    ) { padding ->
        LazyColumn(contentPadding = padding) {
            item { Text(stringResource(R.string.offline_maps_note), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium) }
            items(countries, key = { it.area }) { MapItem(it, maps) }
            item { SettingsTitle(R.string.germany) }
            items(states, key = { it.area }) { MapItem(it, maps) }
        }
    }
}

@Composable
private fun MapItem(map: OfflineMap, maps: OfflineMaps) = ListItem(
    headlineContent = { Text(stringResource(map.area.label)) },
    supportingContent = { MapStatus(map) },
    trailingContent = {
        Row {
            if (map.isLoading) IconAction(R.drawable.ic_close, R.string.cancel_download) { maps.cancel(map.area) }
            else IconAction(R.drawable.ic_download, if (map.isSaved) R.string.map_update else R.string.map_download) { maps.download(map.area) }
            if (map.isSaved) IconAction(R.drawable.ic_delete, R.string.map_delete, enabled = !map.isLoading) { maps.delete(map.area) }
        }
    },
)

@Composable
private fun MapStatus(map: OfflineMap) = Column {
    val date = map.date
    Text(if (date == null) stringResource(R.string.map_size, map.area.megabytes) else LocalResources.current.mapDate(date))
    if (map.hasFailed) Text(stringResource(R.string.map_failed), color = MaterialTheme.colorScheme.error)
    map.progress?.let { LinearProgressIndicator({ it.toFloat() }, Modifier.fillMaxWidth().padding(top = 8.dp)) }
}

private fun Resources.mapDate(date: String): String {
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(configuration.locales[0])
    return getString(R.string.map_date, LocalDate.parse(date).format(formatter))
}
