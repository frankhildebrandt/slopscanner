package io.hildebrandt.slopscanner

import android.app.Application
import io.hildebrandt.slopscanner.model.ModelInstaller
import io.hildebrandt.slopscanner.page.PagePreparer
import io.hildebrandt.slopscanner.recognition.GemmaRecognizer
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.PhotoReader
import io.hildebrandt.slopscanner.rebuild.Fonts
import io.hildebrandt.slopscanner.rebuild.PageRebuilder
import io.hildebrandt.slopscanner.storage.PageImporter
import io.hildebrandt.slopscanner.storage.ScanStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Holds the objects that live as long as the app. */
class ScannerApplication : Application() {
    /** For work that has to be finished even if the screen that started it is closed. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val scans by lazy { ScanStore(File(filesDir, "scans")) }
    val photoLoader by lazy { PhotoLoader(contentResolver) }
    val photoReader by lazy { PhotoReader() }
    val pageImporter by lazy { PageImporter(photoLoader, PagePreparer(photoReader), scans) }
    val pageRebuilder by lazy { PageRebuilder(Fonts(assets)) }
    val installer by lazy { ModelInstaller(this) }
    val gemma by lazy { GemmaRecognizer(installer.modelFile, cacheDir) }

    /** The language model takes a lot of memory, so it is only kept while the app is visible. */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        scope.launch(Dispatchers.IO) { gemma.close() }
    }
}
