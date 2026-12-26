package io.hildebrandt.slopscanner.route

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Lets only one action run at a time, with a [pause] after it. */
internal class Pace(private val pause: Duration, private val clock: TimeSource = TimeSource.Monotonic) {
    private val turn = Mutex()
    private var lastEnd: TimeMark? = null

    /** A waiting caller can use the preceding answer straight away, without another pause or request. */
    suspend fun <T : Any> next(cached: suspend () -> T?, action: suspend () -> T): T = turn.withLock {
        cached()?.let { return@withLock it }
        lastEnd?.let { delay(pause - it.elapsedNow()) }
        try {
            action()
        } finally {
            lastEnd = clock.markNow()
        }
    }
}
