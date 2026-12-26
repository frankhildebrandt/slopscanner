package io.hildebrandt.slopscanner.ui.document

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.event.Event
import io.hildebrandt.slopscanner.export.createCalendarIntent
import io.hildebrandt.slopscanner.model.ModelState
import io.hildebrandt.slopscanner.session.DocumentState
import kotlinx.coroutines.launch

/** Everything in the document that belongs in a calendar. Below it, the language model can search more closely. */
@Composable
fun EventList(
    state: DocumentState,
    modelState: ModelState,
    snackbar: SnackbarHostState,
    onSearch: (language: String) -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
) {
    val addToCalendar = rememberCalendar(snackbar)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.events) { event -> EventItem(event) { addToCalendar(event) } }
        if (!state.isIdle) return@LazyColumn
        if (state.events.isEmpty()) item { Text(stringResource(R.string.no_events), Modifier.padding(8.dp)) }
        if (!state.hasEventNotes && state.markdown.isNotBlank()) item { CloserSearch(modelState, onSearch, onDownload, onCancelDownload) }
    }
}

@Composable
private fun CloserSearch(modelState: ModelState, onSearch: (language: String) -> Unit, onDownload: () -> Unit, onCancelDownload: () -> Unit) {
    val language = stringResource(R.string.prompt_language)
    Column(Modifier.padding(8.dp), Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.closer_search))
        if (modelState == ModelState.Ready) Button({ onSearch(language) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.search_closer)) }
        else ModelDownload(modelState, onDownload, onCancelDownload)
    }
}

/** Returns what hands an event over to the calendar app, or tells that there is none. */
@Composable
private fun rememberCalendar(snackbar: SnackbarHostState): (Event) -> Unit {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    return { event ->
        try {
            context.startActivity(createCalendarIntent(event))
        } catch (_: ActivityNotFoundException) {
            scope.launch { snackbar.showSnackbar(resources.getString(R.string.no_app)) }
        }
    }
}
