package io.hildebrandt.slopscanner.summary

import okio.ByteString.Companion.encodeUtf8

/** Tells whether a [text] is still the one that the language model has worked on. */
internal fun fingerprintOf(text: String): String = text.encodeUtf8().sha256().hex()
