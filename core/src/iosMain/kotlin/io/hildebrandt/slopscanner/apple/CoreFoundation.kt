package io.hildebrandt.slopscanner.apple

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFURLRef
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.posix.memcpy

/** Lends the entries as a dictionary. The values can be numbers, texts and objects of Foundation. */
internal fun <T> useDictionary(vararg entries: Pair<CFStringRef?, Any?>, action: (CFDictionaryRef) -> T): T {
    val dictionary = checkNotNull(
        CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr),
    )
    for ((key, value) in entries) useObject(value) { CFDictionarySetValue(dictionary, key, it) }
    try {
        return action(dictionary)
    } finally {
        CFRelease(dictionary)
    }
}

/** Lends the address of a file. */
internal fun <T> useUrl(path: String, action: (CFURLRef?) -> T): T =
    useObject(NSURL.fileURLWithPath(path)) { @Suppress("UNCHECKED_CAST") action(it as CFURLRef?) }

internal fun <T> useString(text: String, action: (CFStringRef?) -> T): T =
    useObject(text) { @Suppress("UNCHECKED_CAST") action(it as CFStringRef?) }

/** Core Foundation does not count references on its own, so the [value] is released after the [action]. */
private fun <T> useObject(value: Any?, action: (CFTypeRef?) -> T): T {
    val reference = CFBridgingRetain(value)
    try {
        return action(reference)
    } finally {
        if (reference != null) CFRelease(reference)
    }
}

internal fun NSData.toByteArray(): ByteArray = ByteArray(length.toInt()).also { bytes ->
    if (bytes.isNotEmpty()) bytes.usePinned { memcpy(it.addressOf(0), this.bytes, length) }
}
