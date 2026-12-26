package io.hildebrandt.slopscanner.model

import android.app.DownloadManager
import io.hildebrandt.slopscanner.recognition.MODEL_FILE_NAME
import java.io.File
import java.io.IOException
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.encodeUtf8

@OptIn(ExperimentalCoroutinesApi::class)
class ModelInstallerTest {
    private val folder = createTempDirectory().toFile()
    private val model = File(folder, MODEL_FILE_NAME)
    private val partial = File(folder, "$MODEL_FILE_NAME.part")
    private val downloads = FakeDownloads()

    @AfterTest
    fun cleanUp() {
        folder.deleteRecursively()
    }

    @Test
    fun `an existing installation never starts a download`() = runTest {
        model.writeText("installed")
        val installer = ModelInstaller(model, downloads, backgroundScope)
        installer.start()
        runCurrent()
        assertEquals(ModelState.Ready, installer.states.value)
        assertEquals(0, downloads.started)
        assertEquals("installed", model.readText())
    }

    @Test
    fun `an interrupted download is followed once and can be cancelled and restarted`() = runTest {
        downloads.current = Download(42, DownloadManager.STATUS_PAUSED, 50, 100)
        partial.writeText("partial")
        val installer = ModelInstaller(model, downloads, backgroundScope)
        installer.start()
        runCurrent()
        assertEquals(ModelState.Downloading(0.5f, waiting = true), installer.states.value)
        assertEquals(0, downloads.started)
        installer.cancel()
        installer.start()
        runCurrent()
        assertEquals(listOf(42L), downloads.removed)
        assertEquals(1, downloads.started)
        assertFalse(partial.exists())
        assertEquals(ModelState.Downloading(0f, waiting = false), installer.states.value)
    }

    @Test
    fun `a missing or damaged file never becomes the model and retry is possible`() = runTest {
        for (contents in listOf(null, "damaged")) {
            val transfer = FakeDownloads()
            transfer.current = Download(10, DownloadManager.STATUS_SUCCESSFUL, 7, 7)
            contents?.let { partial.writeText(it) }
            val installer = ModelInstaller(model, transfer, backgroundScope)
            runCurrent()
            assertEquals(ModelState.Failed, installer.states.value)
            assertFalse(model.exists())
            assertFalse(partial.exists())
            assertEquals(listOf(10L), transfer.removed)
            installer.start()
            runCurrent()
            assertEquals(1, transfer.started)
        }
    }

    @Test
    fun `the complete file is verified and installed even without an open document`() = runTest {
        partial.writeText("model")
        downloads.current = Download(11, DownloadManager.STATUS_SUCCESSFUL, 5, 5)
        val installer = ModelInstaller(model, downloads, backgroundScope, "model".encodeUtf8().sha256().hex())
        runCurrent()
        assertEquals(ModelState.Ready, installer.states.value)
        assertEquals("model", model.readText())
        assertFalse(partial.exists())
        assertEquals(listOf(11L), downloads.removed)
    }

    @Test
    fun `a completed file survives a lost system download record`() = runTest {
        partial.writeText("model")
        val installer = ModelInstaller(model, downloads, backgroundScope, "model".encodeUtf8().sha256().hex())
        runCurrent()
        assertEquals(ModelState.Ready, installer.states.value)
        assertEquals("model", model.readText())
        assertFalse(partial.exists())
        assertEquals(0, downloads.started)
        assertEquals(emptyList(), downloads.removed)
    }

    @Test
    fun `an unavailable download service can be retried`() = runTest {
        downloads.available = false
        val installer = ModelInstaller(model, downloads, backgroundScope)
        runCurrent()
        assertEquals(ModelState.Failed, installer.states.value)
        downloads.available = true
        installer.start()
        installer.start()
        runCurrent()
        assertEquals(1, downloads.started)
        assertEquals(ModelState.Downloading(0f, waiting = false), installer.states.value)
    }
}

private class FakeDownloads : ModelDownloads {
    var current: Download? = null
    var available = true
    var started = 0
    val removed = mutableListOf<Long>()

    override fun find(file: File): Download? {
        if (!available) throw IOException("Service unavailable")
        return current
    }

    override fun enqueue(file: File) {
        started++
        current = Download(started.toLong(), DownloadManager.STATUS_RUNNING, 0, -1)
    }

    override fun remove(id: Long) {
        removed += id
        current = null
    }
}
