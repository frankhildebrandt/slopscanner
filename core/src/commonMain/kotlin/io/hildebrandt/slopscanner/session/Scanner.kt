package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.export.ExportFolder
import io.hildebrandt.slopscanner.page.PagePreparer
import io.hildebrandt.slopscanner.rebuild.Fonts
import io.hildebrandt.slopscanner.rebuild.PagePrinter
import io.hildebrandt.slopscanner.rebuild.PageRebuilder
import io.hildebrandt.slopscanner.recognition.CodeLocator
import io.hildebrandt.slopscanner.recognition.LanguageModel
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.PhotoReader
import io.hildebrandt.slopscanner.recognition.TextLocator
import io.hildebrandt.slopscanner.route.AnswerCache
import io.hildebrandt.slopscanner.route.DailyLimit
import io.hildebrandt.slopscanner.route.NominatimSearch
import io.hildebrandt.slopscanner.route.OfflineMaps
import io.hildebrandt.slopscanner.route.RouteFinder
import io.hildebrandt.slopscanner.route.WebClient
import io.hildebrandt.slopscanner.stay.DeviceLocator
import io.hildebrandt.slopscanner.stay.HotelSearch
import io.hildebrandt.slopscanner.stay.PlaceWatcher
import io.hildebrandt.slopscanner.stay.StayReminders
import io.hildebrandt.slopscanner.storage.PageImporter
import io.hildebrandt.slopscanner.storage.PageRemaker
import io.hildebrandt.slopscanner.storage.PhotoCompressor
import io.hildebrandt.slopscanner.storage.ScanStore
import io.hildebrandt.slopscanner.storage.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okio.Path

/** What every platform does in its own way. */
class Platform(
    val photoLoader: PhotoLoader,
    val textLocator: TextLocator,
    val codeLocator: CodeLocator,
    val fonts: Fonts,
    val printer: PagePrinter,
    val languageModel: LanguageModel,
    val webClient: WebClient,
    val placeWatcher: PlaceWatcher,
    val deviceLocator: DeviceLocator,
)

/** Holds the objects that live as long as the app. Scans are kept in [files], and the [cache] may be emptied at any time. */
class Scanner(files: Path, val cache: Path, val platform: Platform) {
    /** For work that has to be finished even if the screen that started it is closed. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val settings = Settings(files / "settings.properties")
    val scans = ScanStore(files / "scans", settings)
    val photoCompressor = PhotoCompressor(scans, scope)
    val photoReader = PhotoReader(platform.textLocator)
    private val pagePreparer = PagePreparer(photoReader)
    val pageImporter = PageImporter(platform.photoLoader, pagePreparer, scans)
    val pageRemaker = PageRemaker(platform.photoLoader, pagePreparer, scans)
    val pageRebuilder = PageRebuilder(platform.fonts)
    private val places = NominatimSearch(AnswerCache(cache / "answers"))
    val offlineMaps = OfflineMaps(files / "maps", platform.webClient, scope)
    internal val routeFinder =
        RouteFinder(platform.textLocator, platform.webClient, places, DailyLimit(files / "route-searches.properties"), offlineMaps)
    internal val hotelSearch = HotelSearch(platform.webClient, places)
    val stayReminders = StayReminders(scans, platform.placeWatcher)
    internal val exports = ExportFolder(cache / "shared")

    /** Has to be called once when the app starts, because the system may have forgotten its reminders. */
    fun followStays() {
        scope.launch { stayReminders.follow() }
    }
}
