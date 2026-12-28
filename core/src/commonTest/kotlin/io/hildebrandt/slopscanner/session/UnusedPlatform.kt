package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.Photo
import io.hildebrandt.slopscanner.rebuild.Font
import io.hildebrandt.slopscanner.rebuild.Fonts
import io.hildebrandt.slopscanner.rebuild.InkBounds
import io.hildebrandt.slopscanner.rebuild.PagePrinter
import io.hildebrandt.slopscanner.rebuild.Placement
import io.hildebrandt.slopscanner.rebuild.RebuiltPage
import io.hildebrandt.slopscanner.recognition.CodeLocator
import io.hildebrandt.slopscanner.recognition.LanguageModel
import io.hildebrandt.slopscanner.recognition.ModelAnswer
import io.hildebrandt.slopscanner.recognition.PhotoLoader
import io.hildebrandt.slopscanner.recognition.PhotoSource
import io.hildebrandt.slopscanner.recognition.TextLocator
import io.hildebrandt.slopscanner.route.WebAnswer
import io.hildebrandt.slopscanner.route.WebClient
import io.hildebrandt.slopscanner.stay.DeviceLocator
import io.hildebrandt.slopscanner.stay.MeasuredPlace
import io.hildebrandt.slopscanner.stay.PlaceWatcher
import io.hildebrandt.slopscanner.stay.StayReminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import okio.Path

/** Writes can outlive a view. Let them finish before a test resets the main dispatcher. */
internal suspend fun Scanner.awaitChanges() = scope.coroutineContext.job.children.toList().joinAll()

/** A platform for tests that fails if anything but the given parts is used. */
internal object UnusedPlatform : PhotoLoader, TextLocator, CodeLocator, Fonts, PagePrinter, LanguageModel, WebClient, PlaceWatcher, DeviceLocator {
    override val isInstalled = false

    fun create(
        model: LanguageModel = this,
        loader: PhotoLoader = this,
        locator: TextLocator = this,
        web: WebClient = this,
        watcher: PlaceWatcher = this,
        deviceLocator: DeviceLocator = this,
    ) = Platform(loader, locator, this, this, this, model, web, watcher, deviceLocator)

    override suspend fun load(source: PhotoSource): Photo = unused()
    override suspend fun locate(photo: Photo): Nothing = unused()
    override fun boundsOf(text: String, font: Font): InkBounds = unused()
    override fun print(text: String, font: Font, placement: Placement): FloatArray = unused()
    override fun toPhoto(page: RebuiltPage, scale: Float): Photo = unused()
    override fun toPdf(pages: List<RebuiltPage>, format: PageFormat?): ByteArray = unused()
    override fun answer(prompt: String, photo: Path?): Flow<ModelAnswer> = unused()
    override suspend fun fetch(address: String, form: String?, maxBytes: Int): WebAnswer = unused()
    override suspend fun download(address: String, file: Path, show: (Double) -> Unit) = unused()

    override suspend fun watch(reminders: List<StayReminder>) = unused()
    override suspend fun locate(): MeasuredPlace = unused()

    private fun unused(): Nothing = error("Not needed in this test")
}
