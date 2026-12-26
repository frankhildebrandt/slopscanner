package io.hildebrandt.slopscanner.reminder

import android.content.Context
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import io.hildebrandt.slopscanner.route.GeoPoint
import io.hildebrandt.slopscanner.stay.DeviceLocator
import io.hildebrandt.slopscanner.stay.MeasuredPlace
import kotlinx.coroutines.tasks.await

/** Asks the Play services where the device is. They give up after half a minute. */
class PlayLocator(context: Context) : DeviceLocator {
    private val client = LocationServices.getFusedLocationProviderClient(context)

    override suspend fun locate(): MeasuredPlace? = try {
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
            ?.let { MeasuredPlace(GeoPoint(it.latitude, it.longitude), it.accuracy.toDouble()) }
    } catch (_: ApiException) {
        null
    } catch (_: SecurityException) {
        null
    }
}
