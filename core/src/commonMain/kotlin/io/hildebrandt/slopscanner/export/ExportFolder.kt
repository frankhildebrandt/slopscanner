package io.hildebrandt.slopscanner.export

import io.hildebrandt.slopscanner.document.fileNameOf
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM

/** Even at three UTF-8 bytes per code unit, the name and its extension fit in 255 bytes. */
private const val MAX_STEM_LENGTH = 80
private val EXTENSION = Regex("""\.[a-zA-Z0-9]{1,10}$""")

/** Reserves a place for a file the platform writes itself, such as a newly formatted PDF. */
@Throws(IOException::class, CancellationException::class)
suspend fun reserveExportFile(cache: String, name: String): Path = withContext(Dispatchers.IO) {
    ExportFolder(cache.toPath() / "shared").reserve(name)
}

/** A receiving app may wait to read a file until after another file with the same name has been shared. */
internal class ExportFolder(private val folder: Path, private val clock: Clock = Clock.System) {
    private val files = FileSystem.SYSTEM

    fun write(name: String, content: ByteArray): Path = reserve(name).also { file -> files.write(file) { write(content) } }

    fun reserve(name: String): Path {
        files.createDirectories(folder)
        discardOldExports()
        val directory = folder / Uuid.random().toString()
        files.createDirectory(directory, mustCreate = true)
        return directory / safeName(name)
    }

    /** Also removes files from older versions that used the shared folder directly. */
    private fun discardOldExports() {
        val cutoff = (clock.now() - 1.hours).toEpochMilliseconds()
        for (entry in files.listOrNull(folder).orEmpty()) {
            try {
                val modified = files.metadataOrNull(entry)?.lastModifiedAtMillis ?: continue
                if (modified < cutoff) files.deleteRecursively(entry)
            } catch (_: IOException) {
                // A failed cleanup can wait until the next export.
            }
        }
    }
}

private fun safeName(name: String): String {
    val extension = EXTENSION.find(name)?.value.orEmpty()
    val stem = fileNameOf(name.removeSuffix(extension)).take(MAX_STEM_LENGTH).trimEnd { it.isHighSurrogate() || it.isWhitespace() || it == '.' }
    return stem.ifBlank { "Slopscanner" } + extension
}
