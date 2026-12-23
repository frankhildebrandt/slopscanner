package io.hildebrandt.slopscanner.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Saves a document to a place the user picked or hands it to another app. */
class DocumentExporter(private val context: Context) {
    suspend fun save(file: ExportFile, target: Uri) = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(target, "wt")
            ?: throw IOException("Cannot open $target")
        stream.use { it.write(file.content) }
    }

    /** Writes a temporary file, replacing the previous one, and returns the share sheet for it. */
    suspend fun createShareIntent(file: ExportFile): Intent = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "shared").apply { deleteRecursively(); mkdirs() }
        val shared = File(directory, "${file.name}.${file.format.extension}").apply { writeBytes(file.content) }
        val intent = Intent(Intent.ACTION_SEND)
            .setType(file.format.mimeType)
            .putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(context, "${context.packageName}.files", shared))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        Intent.createChooser(intent, null)
    }
}
