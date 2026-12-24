package io.hildebrandt.slopscanner.storage

import okio.FileSystem
import okio.Path
import okio.SYSTEM

/** Where a new version of a file is written before it takes the place of the old one. */
internal val Path.newVersion: Path get() = checkNotNull(parent) / "$name.new"

/**
 * Replaces the whole [text] of a file at once. If that fails, for example because the disk is full, or if the app is
 * ended meanwhile, the old text is still there.
 */
internal fun Path.replaceText(text: String) {
    val files = FileSystem.SYSTEM
    files.write(newVersion) { writeUtf8(text) }
    files.atomicMove(newVersion, this)
}
