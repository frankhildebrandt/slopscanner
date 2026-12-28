package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.storage.newFolder
import io.hildebrandt.slopscanner.storage.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.SYSTEM

private const val ADDRESS = "https://github.com/frankhildebrandt/slopscanner-maps/releases/latest/download/switzerland.zip"

class OfflineMapsTest {
    private val folder = newFolder()
    private val released = newFolder() / "released.zip"

    private fun CoroutineScope.maps(web: WebClient) = OfflineMaps(folder, web, this)

    private suspend fun OfflineMaps.firstOf(area: MapArea, condition: (OfflineMap) -> Boolean) =
        state.first { maps -> condition(maps.single { it.area == area }) }.single { it.area == area }

    @Test
    fun `a map can be downloaded and deleted again`() = runTest {
        writePackage(released, emptyMap(), emptyList())
        val web = answering(released.toString())
        val maps = backgroundScope.maps(web)
        assertTrue(maps.isEmpty)
        maps.download(MapArea.SWITZERLAND)
        maps.download(MapArea.SWITZERLAND)
        assertEquals(OfflineMap(MapArea.SWITZERLAND, "2026-12-27"), maps.firstOf(MapArea.SWITZERLAND) { !it.isLoading })
        assertEquals(listOf(ADDRESS), web.requests)
        assertFalse(maps.isEmpty)
        assertEquals("2026-12-27", maps.open().single().date)

        val again = backgroundScope.maps(web)
        again.refresh()
        assertTrue(again.firstOf(MapArea.SWITZERLAND) { it.isSaved }.isSaved)
        again.delete(MapArea.SWITZERLAND)
        assertEquals(MapArea.entries.map { OfflineMap(it) }, again.state.value)
        assertTrue(again.isEmpty)
        assertEquals(emptyList(), FileSystem.SYSTEM.list(folder))
    }

    @Test
    fun `an older map stays if a new one cannot be loaded or used`() = runTest {
        writePackage(released, emptyMap(), emptyList())
        backgroundScope.maps(answering(released.toString())).run {
            download(MapArea.BREMEN)
            firstOf(MapArea.BREMEN) { it.isSaved }
        }
        released.writeText("Something else")
        for (web in listOf(answering(released.toString()), answering(null, status = 404))) {
            val maps = backgroundScope.maps(web)
            maps.refresh()
            maps.firstOf(MapArea.BREMEN) { it.isSaved }
            maps.download(MapArea.BREMEN)
            assertEquals(OfflineMap(MapArea.BREMEN, "2026-12-27", hasFailed = true), maps.firstOf(MapArea.BREMEN) { !it.isLoading })
            assertEquals("2026-12-27", maps.open().single().date)
            assertEquals(listOf("bremen.zip"), FileSystem.SYSTEM.list(folder).map { it.name })
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `a new download waits until the cancelled one has ended`() = runTest {
        writePackage(released, emptyMap(), emptyList())
        val hasEnded = CompletableDeferred<Unit>()
        var requests = 0
        val maps = backgroundScope.maps(FakeWeb { _, _ ->
            if (requests++ == 0) withContext(NonCancellable) { hasEnded.await() }
            WebAnswer(200, released.toString())
        })
        maps.download(MapArea.HESSE)
        runCurrent()
        maps.cancel(MapArea.HESSE)
        maps.download(MapArea.HESSE)
        runCurrent()
        assertEquals(1, requests)
        hasEnded.complete(Unit)
        assertTrue(maps.firstOf(MapArea.HESSE) { !it.isLoading }.isSaved)
    }

    @Test
    fun `a download can be cancelled and a damaged map counts as missing`() = runTest {
        val maps = backgroundScope.maps(FakeWeb { _, _ -> awaitCancellation() })
        maps.download(MapArea.BAVARIA)
        assertTrue(maps.firstOf(MapArea.BAVARIA) { it.isLoading }.isLoading)
        maps.cancel(MapArea.BAVARIA)
        assertEquals(OfflineMap(MapArea.BAVARIA), maps.firstOf(MapArea.BAVARIA) { !it.isLoading })

        FileSystem.SYSTEM.createDirectories(folder)
        (folder / "bayern.zip").writeText("damaged")
        maps.refresh()
        assertNull(maps.firstOf(MapArea.BAVARIA) { true }.date)
        assertEquals(0, maps.open().count())
    }
}
