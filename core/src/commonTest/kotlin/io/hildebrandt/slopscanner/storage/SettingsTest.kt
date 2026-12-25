package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PhotoQuality
import kotlin.test.assertEquals
import kotlin.test.Test

class SettingsTest {
    private val file = newFolder() / "app" / "settings.properties"

    @Test
    fun `photos are saved in full quality until the user decides otherwise`() {
        assertEquals(PhotoQuality.FULL, Settings(file).photoQuality)
        Settings(file).photoQuality = PhotoQuality.COMPACT
        assertEquals(PhotoQuality.COMPACT, Settings(file).photoQuality)
    }

    @Test
    fun `an unknown choice does not matter`() {
        files.createDirectories(checkNotNull(file.parent))
        file.writeText("photoQuality=HUGE\n")
        assertEquals(PhotoQuality.FULL, Settings(file).photoQuality)
    }
}
