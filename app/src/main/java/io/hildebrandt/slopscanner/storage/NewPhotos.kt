package io.hildebrandt.slopscanner.storage

import android.content.Context
import java.io.File
import java.util.UUID
import kotlin.time.Duration.Companion.days

private val MAX_AGE = 1.days

/** Photos of the camera that are on their way into a scan. */
private val Context.newPhotos: File get() = File(cacheDir, "photos")

fun Context.newPhoto(): File = File(newPhotos.apply { mkdirs() }, "${UUID.randomUUID()}.jpg")

/** Recent ones are kept, because the system may have ended the app in the middle of a scan that goes on now. */
fun Context.deleteOldPhotos() {
    val oldest = System.currentTimeMillis() - MAX_AGE.inWholeMilliseconds
    newPhotos.listFiles().orEmpty().filter { it.lastModified() < oldest }.forEach { it.delete() }
}
