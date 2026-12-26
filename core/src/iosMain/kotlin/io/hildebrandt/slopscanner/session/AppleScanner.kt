package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.rebuild.BundledFonts
import io.hildebrandt.slopscanner.rebuild.QuartzPrinter
import io.hildebrandt.slopscanner.recognition.QuartzPhotoLoader
import io.hildebrandt.slopscanner.recognition.Transcriber
import io.hildebrandt.slopscanner.recognition.TranscribingModel
import io.hildebrandt.slopscanner.recognition.VisionCodeLocator
import io.hildebrandt.slopscanner.recognition.VisionTextLocator
import io.hildebrandt.slopscanner.route.SessionWebClient
import io.hildebrandt.slopscanner.stay.AppleLocator
import io.hildebrandt.slopscanner.stay.NotifyingWatcher
import io.hildebrandt.slopscanner.stay.PlaceNotifier
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import okio.Path.Companion.toPath

/** Puts the scanner together from the parts for iOS. All folders are given by their paths. */
fun createScanner(files: String, cache: String, fonts: String, transcriber: Transcriber, notifier: PlaceNotifier): Scanner {
    val bundledFonts = BundledFonts(fonts)
    val platform = Platform(
        QuartzPhotoLoader(), VisionTextLocator(), VisionCodeLocator(), bundledFonts, QuartzPrinter(bundledFonts), TranscribingModel(transcriber),
        SessionWebClient(), NotifyingWatcher(notifier), AppleLocator(),
    )
    return Scanner(files.toPath(), cache.toPath(), platform)
}

/** Keeps a document open until its screen is closed. */
class DocumentSession(scanId: String, scanner: Scanner) {
    private val scope = MainScope()

    val document = OpenDocument(scanId, scanner, scope)

    fun close() = scope.cancel()
}
