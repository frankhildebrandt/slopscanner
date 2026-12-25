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

    suspend fun <T> next(action: suspend () -> T): T = turn.withLock {
        lastEnd?.let { delay(pause - it.elapsedNow()) }
        try {
            action()
        } finally {
            lastEnd = clock.markNow()
        }
    }
}
