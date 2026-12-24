package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Photo

/** Finds words and their places in a photo with the text recognition of the platform. */
interface TextLocator {
    suspend fun locate(photo: Photo): PageReading
}
