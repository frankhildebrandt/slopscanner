package io.hildebrandt.slopscanner.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path

/** Saves a document to a place the user picked or hands it to another app. */
class DocumentExporter(private val context: Context) {
    suspend fun save(file: Path, target: Uri) = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(target, "wt")
            ?: throw IOException("Cannot open $target")
        stream.use { output -> file.toFile().inputStream().use { it.copyTo(output) } }
    }

    /** Returns the share sheet for a [file] in the cache or of a scan. */
    fun createShareIntent(file: Path, mimeType: String): Intent {
        val shared = FileProvider.getUriForFile(context, "${context.packageName}.files", file.toFile())
        val intent = Intent(Intent.ACTION_SEND)
            .setType(mimeType)
            .putExtra(Intent.EXTRA_STREAM, shared)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(intent, null)
    }
}
