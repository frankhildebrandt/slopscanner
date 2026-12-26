package io.hildebrandt.slopscanner.page

import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.convert
import platform.darwin.dispatch_apply
import platform.darwin.dispatch_get_global_queue
import platform.posix.QOS_CLASS_USER_INITIATED

/** Without the pool, iOS would keep the [action] and all images it works on until the thread has nothing left to do. */
actual fun forEachParallel(count: Int, action: (index: Int) -> Unit) = autoreleasepool {
    dispatch_apply(count.convert(), dispatch_get_global_queue(QOS_CLASS_USER_INITIATED.convert(), 0u)) { action(it.toInt()) }
}
