package io.hildebrandt.slopscanner.reminder

import android.content.Context
import android.location.LocationManager
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import kotlinx.coroutines.tasks.await

private const val INTERVAL = 60_000L

/** The Play services only watch places while the device also uses networks to find out where it is, not just satellites. */
val Context.hasLocationAccuracy: Boolean
    get() = getSystemService(LocationManager::class.java).isProviderEnabled(LocationManager.NETWORK_PROVIDER)

/** The question of the system whether to turn on the location with its accuracy. Null if the system has nothing to ask. */
suspend fun Context.locationQuestion(): IntentSenderRequest? {
    val location = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, INTERVAL).build()
    val settings = LocationSettingsRequest.Builder().addLocationRequest(location).setAlwaysShow(true).build()
    return try {
        LocationServices.getSettingsClient(this).checkLocationSettings(settings).await()
        null
    } catch (e: ResolvableApiException) {
        IntentSenderRequest.Builder(e.resolution).build()
    } catch (_: ApiException) {
        null
    }
}
