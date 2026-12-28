package io.hildebrandt.slopscanner.reminder

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import io.hildebrandt.slopscanner.stay.PlaceWatcher
import io.hildebrandt.slopscanner.stay.REMINDER_RADIUS
import io.hildebrandt.slopscanner.stay.StayReminder
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.tasks.await
import kotlinx.datetime.toJavaLocalDate

private const val TAG = "GeofenceWatcher"

/** The system does not watch more places for one app. */
private const val MAX_PLACES = 100

/** Lets the Play services tell the [ArrivalReceiver] when the user gets to a hotel. They forget everything on a restart of the device. */
class GeofenceWatcher(private val context: Context) : PlaceWatcher {
    private val client = LocationServices.getGeofencingClient(context)

    /** The Play services add to the intent which place it is, so it has to be mutable. */
    private val arrival: PendingIntent
        get() = PendingIntent.getBroadcast(
            context, 0, Intent(context, ArrivalReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )

    /** Without the Play services or while the location is turned off, nothing is watched until the next start of the app. */
    override suspend fun watch(reminders: List<StayReminder>) {
        try {
            client.removeGeofences(arrival).await()
            if (reminders.isEmpty()) return
            if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                context.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED
            ) return
            client.addGeofences(requestFor(reminders), arrival).await()
        } catch (_: SecurityException) {
            // Permission may have been withdrawn while the Play services were updating the list.
            Log.w(TAG, "Location permission is no longer available")
        } catch (e: ApiException) {
            Log.w(TAG, "No place is watched", e)
        }
    }
}

/** The user already has the card in their hand if they are at the hotel, so only the next arrival counts. */
private fun requestFor(reminders: List<StayReminder>): GeofencingRequest = GeofencingRequest.Builder()
    .setInitialTrigger(0)
    .addGeofences(reminders.take(MAX_PLACES).map { it.toGeofence() })
    .build()

private fun StayReminder.toGeofence(): Geofence = Geofence.Builder()
    .setRequestId(scanId)
    .setCircularRegion(place.point.latitude, place.point.longitude, REMINDER_RADIUS.toFloat())
    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
    .setExpirationDuration(stay.endsOn.toJavaLocalDate().millisUntilOver())
    .build()

private fun LocalDate.millisUntilOver(): Long =
    plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - System.currentTimeMillis()
