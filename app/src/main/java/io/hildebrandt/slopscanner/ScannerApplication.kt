package io.hildebrandt.slopscanner

import android.app.Application
import io.hildebrandt.slopscanner.model.ModelInstaller
import io.hildebrandt.slopscanner.rebuild.AssetFonts
import io.hildebrandt.slopscanner.rebuild.CanvasPrinter
import io.hildebrandt.slopscanner.recognition.AndroidPhotoLoader
import io.hildebrandt.slopscanner.recognition.GemmaModel
import io.hildebrandt.slopscanner.recognition.MlKitCodeLocator
import io.hildebrandt.slopscanner.recognition.MlKitTextLocator
import io.hildebrandt.slopscanner.reminder.GeofenceWatcher
import io.hildebrandt.slopscanner.reminder.PlayLocator
import io.hildebrandt.slopscanner.route.UrlWebClient
import io.hildebrandt.slopscanner.session.Platform
import io.hildebrandt.slopscanner.session.Scanner
import io.hildebrandt.slopscanner.storage.deleteOldPhotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okio.Path.Companion.toOkioPath

/** Holds the objects that live as long as the app. */
class ScannerApplication : Application() {
    val installer by lazy { ModelInstaller(this) }
    val scanner by lazy { Scanner(filesDir.toOkioPath(), cacheDir.toOkioPath(), createPlatform()) }
    private val gemma by lazy { GemmaModel(installer.modelFile, cacheDir) }

    override fun onCreate() {
        super.onCreate()
        scanner.scope.launch(Dispatchers.IO) { deleteOldPhotos() }
        scanner.followStays()
    }

    /** The language model takes a lot of memory, so it is only kept while the app is visible. */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        scanner.scope.launch(Dispatchers.IO) { gemma.close() }
    }

    private fun createPlatform(): Platform {
        val fonts = AssetFonts(assets)
        return Platform(
            AndroidPhotoLoader(contentResolver), MlKitTextLocator(), MlKitCodeLocator(), fonts, CanvasPrinter(fonts), gemma,
            UrlWebClient(), GeofenceWatcher(this), PlayLocator(this),
        )
    }
}
