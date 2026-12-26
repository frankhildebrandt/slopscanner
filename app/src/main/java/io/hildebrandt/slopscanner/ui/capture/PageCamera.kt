package io.hildebrandt.slopscanner.ui.capture

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaActionSound
import android.os.SystemClock
import android.view.Surface
import androidx.camera.camera2.interop.camera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageProxy
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.SessionConfig
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.TorchState
import androidx.camera.core.ViewPort
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.takePicture
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.LifecycleOwner
import io.hildebrandt.slopscanner.capture.CameraView
import io.hildebrandt.slopscanner.capture.PICTURE_EDGE
import io.hildebrandt.slopscanner.capture.PICTURE_MILLIS
import io.hildebrandt.slopscanner.recognition.smallCopy
import java.io.File
import java.util.concurrent.Executor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The camera on the back. It reports on the [watcher] what it sees, but not faster than [onView] can take it. */
class PageCamera(private val context: Context, private val watcher: Executor, private val onView: (CameraView) -> Unit) {
    private val lens = LensWatch()
    private val tilt = TiltSensor(context)
    private val sound = MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) }
    private var camera: Camera? = null
    private var lastReport = 0L

    private val _viewfinder = MutableStateFlow<SurfaceRequest?>(null)
    val viewfinder: StateFlow<SurfaceRequest?> = _viewfinder.asStateFlow()

    private val preview = Preview.Builder().setResolutionSelector(wholeSensor).build()
        .apply { setSurfaceProvider { _viewfinder.value = it } }
    private val capture = ImageCapture.Builder().setResolutionSelector(wholeSensor)
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
    private val analysis = ImageAnalysis.Builder().setResolutionSelector(wholeSensor)
        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
        .setOutputImageRotationEnabled(true).build()
        .apply { setAnalyzer(watcher) { picture -> picture.use(::report) } }

    /**
     * Runs whenever the [owner] is visible. Photos show what fits into the [screen] and nothing else. Throws an
     * [IllegalArgumentException] or an [InitializationException] without a camera.
     */
    suspend fun open(owner: LifecycleOwner, screen: ViewPort) {
        val provider = ProcessCameraProvider.awaitInstance(context)
        val session = SessionConfig.Builder(preview, capture, analysis)
            .setViewPort(screen)
            .camera2Interop { setRepeatingCaptureCallback(watcher, lens) }
            .build()
        provider.unbindAll()
        camera = provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, session)
    }

    /** The system turns the lamp off when the app is left, so this is meant to be called again and again. */
    fun turnLamp(isOn: Boolean) {
        val camera = camera?.takeIf { it.cameraInfo.hasFlashUnit() } ?: return
        if (isOn != (camera.cameraInfo.torchState.value == TorchState.ON)) camera.cameraControl.enableTorch(isOn)
    }

    /** Takes a photo in full size, with the usual sound. Throws an [androidx.camera.core.ImageCaptureException] if that fails. */
    suspend fun takePhoto(file: File) {
        capture.targetRotation = surfaceRotation(tilt.quartersToUpright())
        capture.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            onCaptureStarted = { sound.play(MediaActionSound.SHUTTER_CLICK) },
        )
    }

    fun close() = sound.release()

    private fun report(picture: ImageProxy) {
        val info = camera?.cameraInfo ?: return
        val now = SystemClock.elapsedRealtime()
        if (now - lastReport < PICTURE_MILLIS) return
        lastReport = now
        val pixels = picture.toVisibleBitmap().smallCopy(PICTURE_EDGE)
        onView(CameraView(pixels, now, lens.light, lens.isFocused, lens.isAtNearLimit(info)))
    }
}

/** The rotations of the system count to the left. */
private fun surfaceRotation(quarters: Int): Int = when (quarters) {
    1 -> Surface.ROTATION_270
    2 -> Surface.ROTATION_180
    3 -> Surface.ROTATION_90
    else -> Surface.ROTATION_0
}

private fun ImageProxy.toVisibleBitmap(): Bitmap =
    Bitmap.createBitmap(toBitmap(), cropRect.left, cropRect.top, cropRect.width(), cropRect.height())

/** Sensors have this shape. Any other one would cut something off, so that the parts of the camera would see different things. */
private val wholeSensor = ResolutionSelector.Builder()
    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
    .build()
