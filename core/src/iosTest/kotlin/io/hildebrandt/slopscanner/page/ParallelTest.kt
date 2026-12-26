package io.hildebrandt.slopscanner.page

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.value
import platform.darwin.TASK_VM_INFO
import platform.darwin.mach_msg_type_number_tVar
import platform.darwin.mach_task_self_
import platform.darwin.natural_tVar
import platform.darwin.task_info
import platform.darwin.task_vm_info_data_t

private const val MEGABYTE = 1 shl 20
private const val IMAGES = 200

/** iOS ends an app that takes too much memory, and an iPhone 13 allows about two gigabytes. */
class ParallelTest {
    @Test
    fun `images that are done do not stay in memory`() {
        val before = usedMegabytes()
        repeat(IMAGES) {
            val image = IntArray(4 * MEGABYTE)
            parallelRows(2048) { rows -> for (row in rows) image[row * 2048] = 1 }
        }
        val growth = usedMegabytes() - before
        assertTrue(growth < 1000, "$IMAGES images of 16 MB took $growth MB")
    }

    /** What iOS counts against the limit of an app. */
    private fun usedMegabytes(): Long = memScoped {
        val info = alloc<task_vm_info_data_t>()
        val count = alloc<mach_msg_type_number_tVar>()
        count.value = (sizeOf<task_vm_info_data_t>() / sizeOf<natural_tVar>()).convert()
        task_info(mach_task_self_, TASK_VM_INFO.convert(), info.ptr.reinterpret(), count.ptr)
        info.phys_footprint.toLong() / MEGABYTE
    }
}
