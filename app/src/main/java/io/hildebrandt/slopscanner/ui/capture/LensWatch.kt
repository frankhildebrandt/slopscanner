package io.hildebrandt.slopscanner.ui.capture

import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import androidx.camera.camera2.interop.cameraCharacteristics
import androidx.camera.core.CameraInfo
import io.hildebrandt.slopscanner.capture.lightValue
import kotlin.math.abs

private const val NANOS = 1e9
private const val BASE_BOOST = 100.0

/** How precise the distance to its limit is that a lens tells. */
private const val TOLERANCE = 0.05f

private val UNFOCUSED = setOf(
    CameraMetadata.CONTROL_AF_STATE_PASSIVE_SCAN,
    CameraMetadata.CONTROL_AF_STATE_PASSIVE_UNFOCUSED,
    CameraMetadata.CONTROL_AF_STATE_ACTIVE_SCAN,
    CameraMetadata.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED,
)

/** Keeps what the camera last told about light and focus. A lens that cannot focus counts as focused. */
class LensWatch : CameraCaptureSession.CaptureCallback() {
    @Volatile
    private var last: CaptureResult? = null

    /** Null if the camera does not tell it. */
    val light: Double?
        get() {
            val result = last ?: return null
            val aperture = result[CaptureResult.LENS_APERTURE] ?: return null
            val nanos = result[CaptureResult.SENSOR_EXPOSURE_TIME] ?: return null
            val iso = result[CaptureResult.SENSOR_SENSITIVITY] ?: return null
            val boost = (result[CaptureResult.CONTROL_POST_RAW_SENSITIVITY_BOOST] ?: BASE_BOOST.toInt()) / BASE_BOOST
            return lightValue(aperture.toDouble(), nanos / NANOS, iso * boost)
        }

    val isFocused: Boolean get() = last?.get(CaptureResult.CONTROL_AF_STATE) !in UNFOCUSED

    /** Both distances are in diopters, which are larger the closer something is. Some cameras tell one that is impossible. */
    fun isAtNearLimit(camera: CameraInfo): Boolean {
        val nearest = camera.cameraCharacteristics[CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE] ?: return false
        val current = last?.get(CaptureResult.LENS_FOCUS_DISTANCE) ?: return false
        return nearest > 0 && abs(current / nearest - 1) <= TOLERANCE
    }

    override fun onCaptureCompleted(session: CameraCaptureSession, request: CaptureRequest, result: TotalCaptureResult) {
        last = result
    }
}
