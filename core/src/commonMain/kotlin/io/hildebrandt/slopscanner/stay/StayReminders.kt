package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.storage.Scan
import io.hildebrandt.slopscanner.storage.ScanStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** How close to the hotel the user is reminded, in meters. Phones cannot tell much smaller distances reliably. */
const val REMINDER_RADIUS = 200.0

/** Tells the PINs of a [stay] as soon as the user is near the [place]. It belongs to the scan of the key card. */
data class StayReminder(val scanId: String, val stay: Stay, val place: HotelPlace) {
    /** Null if neither the card nor the user has told what the hotel is called. */
    val title: String? get() = stay.hotel ?: place.query.ifEmpty { null }
}

/** Watches for the user to come near a place, even while the app is closed. That is up to the system. */
interface PlaceWatcher {
    /** Replaces everything that has been watched for until now. Does nothing if the user has not allowed it. */
    suspend fun watch(reminders: List<StayReminder>)
}

/** Keeps the [watcher] up to date with the [scans]: a changed PIN counts at once, and a deleted scan reminds of nothing. */
class StayReminders(private val scans: ScanStore, private val watcher: PlaceWatcher) {
    /** Never ends. */
    internal suspend fun follow() = scans.scans.map { it.findReminders() }.distinctUntilChanged().collect(watcher::watch)

    /** For when the user has given a permission, some time has passed, or the system has forgotten everything. */
    suspend fun refresh() = watcher.watch(scans.scans.first().findReminders())

    /** Null if there is nothing to remind of any more. */
    suspend fun find(scanId: String): StayReminder? = scans.scans.first().findReminders().find { it.scanId == scanId }
}

private suspend fun List<Scan>.findReminders(): List<StayReminder> = withContext(Dispatchers.Default) { mapNotNull { it.reminder } }

private val Scan.reminder: StayReminder?
    get() {
        val place = hotelPlace ?: return null
        return stay?.takeIf { !it.isOver }?.let { StayReminder(id, it, place) }
    }
