package io.hildebrandt.slopscanner.capture

/** Measures for how long something has been the case without a break. */
internal class Streak {
    private var start: Long? = null

    /** The duration in the unit of [now], which is 0 at the beginning and whenever it is not the case. */
    fun follow(isCase: Boolean, now: Long): Long {
        if (!isCase) start = null
        else if (start == null) start = now
        return start?.let { now - it } ?: 0
    }
}
