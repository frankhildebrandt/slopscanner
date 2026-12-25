package io.hildebrandt.slopscanner.export

import okio.FileSystem
import okio.Path
import okio.SYSTEM

/** Holds the one file that is being handed to another app. */
internal class ExportFolder(private val folder: Path) {
    /** Writes a file in place of the last one. */
    fun write(name: String, content: ByteArray): Path {
        FileSystem.SYSTEM.deleteRecursively(folder)
        FileSystem.SYSTEM.createDirectories(folder)
        return (folder / name).also { file -> FileSystem.SYSTEM.write(file) { write(content) } }
    }
}
