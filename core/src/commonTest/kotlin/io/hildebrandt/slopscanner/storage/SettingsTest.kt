package io.hildebrandt.slopscanner.storage

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsTest {
    private val file = newFolder() / "app" / "settings.properties"

    @Test
    fun `photos are not compressed until the user decides otherwise`() {
        assertFalse(Settings(file).compressesPhotos)
        Settings(file).compressesPhotos = true
        assertTrue(Settings(file).compressesPhotos)
    }

    @Test
    fun `an unknown choice does not matter`() {
        files.createDirectories(checkNotNull(file.parent))
        file.writeText("compressPhotos=maybe\n")
        assertFalse(Settings(file).compressesPhotos)
    }
}
