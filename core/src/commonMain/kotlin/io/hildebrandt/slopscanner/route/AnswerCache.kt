package io.hildebrandt.slopscanner.route

import io.hildebrandt.slopscanner.storage.replaceText
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.SYSTEM

private const val MAX_ANSWERS = 200

/** Keeps answers in a [folder], so that nobody is asked the same twice. The oldest ones make room for new ones. */
internal class AnswerCache(private val folder: Path) {
    private val files = FileSystem.SYSTEM

    operator fun get(request: String): String? = try {
        fileOf(request).takeIf(files::exists)?.let { file -> files.read(file) { readUtf8() } }
    } catch (_: IOException) {
        null
    }

    /** Without space on the disk, the service is just asked again the next time. */
    operator fun set(request: String, answer: String) {
        try {
            files.createDirectories(folder)
            fileOf(request).replaceText(answer)
            files.list(folder).sortedByDescending { files.metadata(it).lastModifiedAtMillis }.drop(MAX_ANSWERS).forEach(files::delete)
        } catch (_: IOException) {
        }
    }

    private fun fileOf(request: String) = folder / request.encodeUtf8().sha256().hex()
}
