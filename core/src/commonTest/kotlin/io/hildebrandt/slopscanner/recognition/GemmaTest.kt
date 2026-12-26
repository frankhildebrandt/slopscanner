package io.hildebrandt.slopscanner.recognition

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GemmaTest {
    @Test
    fun `the file is pinned to one revision and has a SHA-256 digest`() {
        assertTrue(MODEL_URL.startsWith("https://"))
        assertEquals(MODEL_FILE_NAME, MODEL_URL.substringAfterLast('/'))
        assertTrue(MODEL_URL.substringAfter("/resolve/").substringBefore('/').matches(Regex("[0-9a-f]{40}")))
        assertTrue(MODEL_SHA256.matches(Regex("[0-9a-f]{64}")))
    }

    @Test
    fun `progress handles unknown lengths and transfers larger than two gigabytes`() {
        assertEquals(0.0, modelProgress(25, -1))
        assertEquals(0.0, modelProgress(25, 0))
        assertEquals(0.0, modelProgress(-1, 100))
        assertEquals(0.9, modelProgress(2_250_000_000, 2_500_000_000))
        assertEquals(1.0, modelProgress(1024, 1010))
    }
}
