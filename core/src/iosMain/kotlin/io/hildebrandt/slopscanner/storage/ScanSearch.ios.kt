package io.hildebrandt.slopscanner.storage

import kotlinx.cinterop.BetaInteropApi
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.decomposedStringWithCanonicalMapping

@OptIn(BetaInteropApi::class)
internal actual fun String.decomposed(): String = NSString.create(string = this).decomposedStringWithCanonicalMapping
