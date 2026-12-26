package io.hildebrandt.slopscanner.ui.stay

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.stay.HotelPlace
import io.hildebrandt.slopscanner.stay.OpenReminder
import io.hildebrandt.slopscanner.stay.ReminderFailure
import io.hildebrandt.slopscanner.stay.ReminderState
import io.hildebrandt.slopscanner.stay.Stay
import io.hildebrandt.slopscanner.ui.openSettings

/** Where and when a [stay] is, and the [reminder] that shows its PINs near the hotel. */
@Composable
fun StayCard(stay: Stay, reminder: OpenReminder, onLink: (String) -> Unit, onAllowed: () -> Unit) {
    val state by reminder.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hasPlayServices = remember { GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS }
    val place = state.place
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
            Text(stay.hotel ?: stringResource(R.string.stay), style = MaterialTheme.typography.titleMedium)
            Text(stay.daysText(LocalResources.current))
            when {
                stay.isOver -> Note(stringResource(R.string.stay_over))
                !hasPlayServices -> Note(stringResource(R.string.stay_unavailable))
                place != null -> ActiveReminder(stay, place, state.failure, onLink, onAllowed, reminder::turnOff)
                else -> ReminderForm(stay, state, reminder::turnOn, reminder::turnOnHere)
            }
        }
    }
}

/** Lets the user check what will be searched for, because a card does not always tell where the hotel is. */
@Composable
private fun ColumnScope.ReminderForm(stay: Stay, state: ReminderState, onSearch: (String) -> Unit, onHere: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf(stay.address ?: stay.hotel.orEmpty()) }
    var isHere by rememberSaveable { mutableStateOf(false) }
    val access = rememberReminderAccess { if (isHere) onHere(query) else onSearch(query) }
    val canSearch = query.isNotBlank() && !state.isSearching

    fun remind(here: Boolean) {
        isHere = here
        access.ask()
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.isSearching,
        label = { Text(stringResource(R.string.stay_query)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions { if (canSearch) remind(here = false) },
        singleLine = true,
    )
    state.failure?.let { Failure(it.message) }
    if (access.isDenied) AccessDenied()
    Note(stringResource(R.string.stay_sends))
    if (state.isSearching) LinearProgressIndicator(Modifier.fillMaxWidth())
    Button({ remind(here = false) }, Modifier.align(Alignment.End), enabled = canSearch) { Text(stringResource(R.string.stay_remind)) }
    TextButton({ remind(here = true) }, Modifier.align(Alignment.End), enabled = !state.isSearching) { Text(stringResource(R.string.stay_here)) }
}

/** Shows which place was found, because a hotel of the same name can be anywhere. */
@Composable
private fun ColumnScope.ActiveReminder(
    stay: Stay,
    place: HotelPlace,
    failure: ReminderFailure?,
    onLink: (String) -> Unit,
    onAllowed: () -> Unit,
    onStop: () -> Unit,
) {
    val access = rememberReminderAccess {}
    LaunchedEffect(access.isAllowed) { if (access.isAllowed) onAllowed() }
    if (access.isAllowed) Text(stringResource(R.string.stay_active, stay.endText(LocalResources.current))) else AccessDenied()
    Text(place.address ?: stringResource(R.string.stay_here_place), style = MaterialTheme.typography.bodyMedium)
    if (place.address != null) Note("© OpenStreetMap contributors")
    failure?.let { Failure(it.message) }
    TextButton({ onLink(place.mapLink) }, Modifier.align(Alignment.End)) { Text(stringResource(R.string.show_on_map)) }
    TextButton(onStop, Modifier.align(Alignment.End)) { Text(stringResource(R.string.stay_stop)) }
}

@Composable
private fun ColumnScope.AccessDenied() {
    val context = LocalContext.current
    Failure(R.string.stay_denied)
    TextButton({ context.openSettings() }, Modifier.align(Alignment.End)) { Text(stringResource(R.string.open_settings)) }
}

@Composable
private fun Failure(@StringRes message: Int) =
    Text(stringResource(message), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)

@Composable
private fun Note(text: String) = Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)

private val ReminderFailure.message: Int
    @StringRes get() = when (this) {
        ReminderFailure.CONTAINS_PIN -> R.string.stay_remove_pin
        ReminderFailure.NOT_FOUND -> R.string.stay_not_found
        ReminderFailure.BUSY -> R.string.route_busy
        ReminderFailure.OFFLINE -> R.string.stay_offline
        ReminderFailure.SERVICE_FAILED -> R.string.route_service_failed
        ReminderFailure.LOCATION_UNKNOWN -> R.string.stay_location_unknown
        ReminderFailure.NOT_SAVED -> R.string.save_failed
    }
