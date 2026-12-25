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
import kotlinx.coroutines.flow.Flow
import okio.Path

/** A platform for tests that fails if anything but the given parts is used. */
internal object UnusedPlatform : PhotoLoader, TextLocator, CodeLocator, Fonts, PagePrinter, LanguageModel, WebClient {
    override val isInstalled = false

    fun create(model: LanguageModel = this, loader: PhotoLoader = this, locator: TextLocator = this, web: WebClient = this) =
        Platform(loader, locator, this, this, this, model, web)

    override suspend fun load(source: PhotoSource): Photo = unused()
    override suspend fun locate(photo: Photo): Nothing = unused()
    override fun boundsOf(text: String, font: Font): InkBounds = unused()
    override fun print(text: String, font: Font, placement: Placement): FloatArray = unused()
    override fun toPhoto(page: RebuiltPage, scale: Float): Photo = unused()
    override fun toPdf(pages: List<RebuiltPage>, format: PageFormat?): ByteArray = unused()
    override fun answer(prompt: String, photo: Path?): Flow<ModelAnswer> = unused()
    override suspend fun fetch(address: String, form: String?, maxBytes: Int): WebAnswer = unused()

    private fun unused(): Nothing = error("Not needed in this test")
}
