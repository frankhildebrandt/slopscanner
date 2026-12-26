package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.route.GeoPoint
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLLocationAccuracyNearestTenMeters
import platform.Foundation.NSError
import platform.darwin.NSObject

/** Asks iOS where the device is, which takes up to ten seconds. */
internal class AppleLocator : DeviceLocator {
    override suspend fun locate(): MeasuredPlace? = withContext(Dispatchers.Main) { Measurement().await() }
}

/** A single measurement. It has to be used on the main thread, where iOS gives its answers. */
private class Measurement : NSObject(), CLLocationManagerDelegateProtocol {
    private val manager = CLLocationManager()
    private val answer = CompletableDeferred<MeasuredPlace?>()

    suspend fun await(): MeasuredPlace? {
        manager.delegate = this
        manager.desiredAccuracy = kCLLocationAccuracyNearestTenMeters
        manager.requestLocation()
        return try {
            answer.await()
        } finally {
            manager.stopUpdatingLocation()
        }
    }

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        answer.complete((didUpdateLocations.last() as CLLocation).toMeasuredPlace())
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        answer.complete(null)
    }
}

private fun CLLocation.toMeasuredPlace() = MeasuredPlace(coordinate.useContents { GeoPoint(latitude, longitude) }, horizontalAccuracy)
