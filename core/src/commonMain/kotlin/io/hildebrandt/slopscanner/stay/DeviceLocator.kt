package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.route.GeoPoint

/** Where the device is, give or take the [accuracy] in meters. */
class MeasuredPlace(val point: GeoPoint, val accuracy: Double)

/** Finds out where the device is. The user has to have allowed that before. */
interface DeviceLocator {
    /** Measures once. Null if the system does not know. */
    suspend fun locate(): MeasuredPlace?
}
