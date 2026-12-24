package io.hildebrandt.slopscanner.storage

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import io.hildebrandt.slopscanner.recognition.PhotoSource
import io.hildebrandt.slopscanner.recognition.findPdfPages
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PDF = "application/pdf"

/** The photos and PDFs that another app has handed over. Empty if this is about something else. */
fun Intent.sharedFiles(): List<Uri> = when (action) {
    Intent.ACTION_VIEW -> listOfNotNull(data)
    Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java))
    Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(this, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
    else -> emptyList()
}

fun Uri.toSource() = PhotoSource(toString())

/**
 * Takes PDFs apart into their pages, which show nothing but paper. Throws an [IOException] if one of them
 * is broken or protected.
 */
suspend fun ContentResolver.toNewPages(files: List<Uri>): NewPages = withContext(Dispatchers.IO) {
    val pdfs = files.filter { getType(it) == PDF }
    try {
        NewPages(files.flatMap { if (it in pdfs) findPdfPages(it) else listOf(it.toSource()) }, isCropped = pdfs.size == files.size)
    } catch (e: SecurityException) {
        throw IOException(e)
    }
}
