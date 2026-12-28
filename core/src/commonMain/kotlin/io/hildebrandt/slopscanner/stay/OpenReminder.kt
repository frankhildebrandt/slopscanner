package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.finding.PinNumbers
import io.hildebrandt.slopscanner.route.RouteException
import io.hildebrandt.slopscanner.route.RouteFailure
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.session.Scanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.IOException

/** Why there is no reminder. */
enum class ReminderFailure { CONTAINS_PIN, NOT_FOUND, BUSY, OFFLINE, SERVICE_FAILED, LOCATION_UNKNOWN, NOT_SAVED }

/** The user is reminded at the [place], which is null as long as they do not want that. */
data class ReminderState(val place: HotelPlace? = null, val isSearching: Boolean = false, val failure: ReminderFailure? = null)

/**
 * Lets the user turn the reminder of a key card on and off. Nothing is sent before [turnOn]. The search ends with the
 * [viewScope], which has to run on the main thread.
 */
class OpenReminder internal constructor(
    private val scanId: String,
    private val app: Scanner,
    private val viewScope: CoroutineScope,
    private val document: StateFlow<DocumentState>,
) {
    private val _state = MutableStateFlow(ReminderState())
    val state: StateFlow<ReminderState> = _state.asStateFlow()

    private val loading: Job = viewScope.launch {
        val place = app.scans.find(scanId)?.hotelPlace
        _state.update { it.copy(place = place) }
    }

    /** Looks up where the hotel is and reminds the user there. The [query] is its name with a city, or its address. */
    fun turnOn(query: String) = search {
        // An edit can already be visible while it is still being saved.
        val pins = withContext(Dispatchers.Default) {
            val current = document.value
            val findings = if (current.pages.isEmpty()) app.scans.find(scanId)?.findings else current.findings
            findings?.let(::PinNumbers)
        } ?: return@search ReminderState(failure = ReminderFailure.NOT_SAVED)
        val place = app.hotelSearch.find(query.trim(), pins) ?: return@search ReminderState(failure = ReminderFailure.CONTAINS_PIN)
        save(place)
    }

    /** Reminds the user where they are right now, without sending anything. The [query] is what they call the hotel, if anything. */
    fun turnOnHere(query: String) = search {
        val here = app.platform.deviceLocator.locate()?.takeIf { it.accuracy <= REMINDER_RADIUS }
        if (here == null) ReminderState(failure = ReminderFailure.LOCATION_UNKNOWN) else save(HotelPlace(query.trim(), address = null, here.point))
    }

    /** Shows that something is going on until the [action] tells what has come out of it. */
    private fun search(action: suspend () -> ReminderState) {
        if (state.value.isSearching) return
        _state.update { it.copy(isSearching = true, failure = null) }
        viewScope.launch {
            loading.join()
            _state.value = try {
                action()
            } catch (e: RouteException) {
                ReminderState(failure = e.failure.toReminderFailure())
            } catch (_: IOException) {
                ReminderState(failure = ReminderFailure.OFFLINE)
            }
        }
    }

    fun turnOff() {
        app.scope.launch { _state.value = save(null) }
    }

    /** What the state is after the [place] has been saved, or if that is not possible. */
    private suspend fun save(place: HotelPlace?): ReminderState = try {
        app.scans.saveHotelPlace(scanId, place)
        ReminderState(place)
    } catch (_: IOException) {
        state.value.copy(isSearching = false, failure = ReminderFailure.NOT_SAVED)
    }
}

private fun RouteFailure.toReminderFailure(): ReminderFailure = when (this) {
    RouteFailure.NOT_FOUND -> ReminderFailure.NOT_FOUND
    RouteFailure.BUSY -> ReminderFailure.BUSY
    RouteFailure.OFFLINE -> ReminderFailure.OFFLINE
    else -> ReminderFailure.SERVICE_FAILED
}
