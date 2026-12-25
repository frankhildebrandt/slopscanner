package io.hildebrandt.slopscanner.ui.capture

import android.app.Application
import android.content.Context
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.InitializationException
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.ViewPort
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.hildebrandt.slopscanner.capture.CameraView
import io.hildebrandt.slopscanner.capture.CaptureGuide
import io.hildebrandt.slopscanner.capture.CaptureMode
import io.hildebrandt.slopscanner.capture.Guidance
import io.hildebrandt.slopscanner.capture.Hint
import io.hildebrandt.slopscanner.storage.newPhoto
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val PHOTOS_KEY = "photos"
private const val MODE_KEY = "mode"

/** Takes photos of pages until the user is done. */
class CaptureViewModel(application: Application, private val savedState: SavedStateHandle) : AndroidViewModel(application) {
    private val settings = application.getSharedPreferences("capture", Context.MODE_PRIVATE)
    private val watcher = Executors.newSingleThreadExecutor()
    private val camera = PageCamera(application, watcher, ::follow)

    /** Only used on the [watcher]. */
    private val guide = CaptureGuide()

    val viewfinder: StateFlow<SurfaceRequest?> = camera.viewfinder

    /** The paths of all photos so far. */
    val photos: StateFlow<List<String>> = savedState.getStateFlow(PHOTOS_KEY, emptyList())

    var mode by mutableStateOf(CaptureMode.entries.find { it.name == settings.getString(MODE_KEY, null) } ?: CaptureMode.AUTO)
        private set

    /** Null until the camera has seen something. */
    var guidance by mutableStateOf<Guidance?>(null)
        private set

    var isTaking by mutableStateOf(false)
        private set

    val hint: Hint? get() = if (isTaking) Hint.HOLD_STILL else guidance?.hint

    var hasFailed by mutableStateOf(false)
        private set

    /** What the user wants, or null if that is up to the assistant. */
    private var chosenLamp by mutableStateOf<Boolean?>(null)

    val isLampOn: Boolean get() = chosenLamp ?: (guidance?.needsLamp == true)

    /** Has to be called again if the [screen] changes. */
    fun open(owner: LifecycleOwner, screen: ViewPort) {
        viewModelScope.launch {
            try {
                camera.open(owner, screen)
            } catch (_: IllegalArgumentException) {
                hasFailed = true
            } catch (_: InitializationException) {
                hasFailed = true
            }
        }
    }

    fun choose(mode: CaptureMode) {
        this.mode = mode
        settings.edit { putString(MODE_KEY, mode.name) }
    }

    fun toggleLamp() {
        chosenLamp = !isLampOn
    }

    /** For the button. The page in sight is not taken once more on its own. */
    fun takePhoto() {
        if (isTaking) return
        watcher.execute(guide::photoTaken)
        savePhoto()
    }

    fun discardLastPhoto() {
        val last = photos.value.lastOrNull() ?: return
        keep(photos.value - last)
        File(last).delete()
        watcher.execute(guide::photoDiscarded)
    }

    override fun onCleared() {
        camera.close()
        watcher.shutdown()
    }

    /** Runs on the [watcher]. */
    private fun follow(view: CameraView) {
        if (isTaking) return
        val next = guide.follow(view, mode)
        viewModelScope.launch {
            guidance = next
            camera.turnLamp(isLampOn)
            if (next.takesPhoto && !isTaking) savePhoto()
        }
    }

    private fun savePhoto() {
        isTaking = true
        hasFailed = false
        viewModelScope.launch {
            val file = getApplication<Application>().newPhoto()
            try {
                camera.takePhoto(file)
                keep(photos.value + file.path)
            } catch (_: ImageCaptureException) {
                hasFailed = true
            } finally {
                isTaking = false
            }
        }
    }

    private fun keep(photos: List<String>) {
        savedState[PHOTOS_KEY] = ArrayList(photos)
    }
}
