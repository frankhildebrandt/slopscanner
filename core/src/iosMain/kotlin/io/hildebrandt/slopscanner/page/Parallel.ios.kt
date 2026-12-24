package io.hildebrandt.slopscanner.page

import kotlinx.cinterop.convert
import platform.darwin.dispatch_apply
import platform.darwin.dispatch_get_global_queue
import platform.posix.QOS_CLASS_USER_INITIATED

actual fun forEachParallel(count: Int, action: (index: Int) -> Unit) =
    dispatch_apply(count.convert(), dispatch_get_global_queue(QOS_CLASS_USER_INITIATED.convert(), 0u)) { action(it.toInt()) }
