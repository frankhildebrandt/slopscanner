package io.hildebrandt.slopscanner.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.ui.IconAction
import io.hildebrandt.slopscanner.ui.label

/** Shows where the user is, or a field for the [query] while they search. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryBar(place: LibraryPlace, query: String?, onQuery: (String?) -> Unit, onBack: () -> Unit, onSettings: () -> Unit) {
    if (query == null) {
        TopAppBar(
            title = { PlaceTitle(place) },
            navigationIcon = { if (place != LibraryPlace.Start) IconAction(R.drawable.ic_arrow_back, R.string.back, onClick = onBack) },
            actions = {
                IconAction(R.drawable.ic_search, R.string.search) { onQuery("") }
                if (place == LibraryPlace.Start) IconAction(R.drawable.ic_settings, R.string.settings, onClick = onSettings)
            },
        )
        return
    }
    BackHandler { onQuery(null) }
    TopAppBar(
        title = { SearchField(query, onQuery) },
        navigationIcon = { IconAction(R.drawable.ic_arrow_back, R.string.back) { onQuery(null) } },
    )
}

@Composable
private fun PlaceTitle(place: LibraryPlace) = when (place) {
    LibraryPlace.Start -> AppName()
    LibraryPlace.Scans -> Text(stringResource(R.string.all_scans))
    is LibraryPlace.Directory -> Text(stringResource(place.kind.label))
}

@Composable
private fun AppName() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Bookmark()
        Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
    }
}

/** Opens the keyboard at once, but not when the user comes back from a scan that was found. */
@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { if (query.isEmpty()) focus.requestFocus() }
    TextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        placeholder = { Text(stringResource(R.string.search_hint)) },
        trailingIcon = {
            if (query.isNotEmpty()) IconAction(R.drawable.ic_close, R.string.clear) { onQuery(""); focus.requestFocus() }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}
