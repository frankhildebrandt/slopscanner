package io.hildebrandt.slopscanner.storage

import kotlin.random.Random
import okio.FileSystem
import okio.Path
import okio.SYSTEM

internal val files = FileSystem.SYSTEM

/** A new and empty folder that no other test uses. */
internal fun newFolder(): Path =
    (FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "slopscanner-test-${Random.nextLong().toULong()}").also(files::createDirectories)

internal fun Path.writeText(text: String) = files.write(this) { writeUtf8(text) }

internal fun Path.readText(): String = files.read(this) { readUtf8() }
