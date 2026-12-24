package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.Preparation
import io.hildebrandt.slopscanner.page.PreparationStep
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How many steps the work may be ahead of what is shown, which is about one page. */
private const val MAX_WAITING_STEPS = 3

/** What is being done to one of several photos, which are counted from 0. */
class ImportProgress(val photo: Int, val photoCount: Int, val preparation: Preparation)

/** Long enough for the apps to show what happens to the photo and for the user to see it. */
private val PreparationStep.minDuration: Duration
    get() = if (this == PreparationStep.SEARCHING) Duration.ZERO else 1100.milliseconds

/**
 * Tells [onProgress] about the steps of some [work], but only as fast as one can follow them. Meanwhile the work goes on.
 * Returns once all of them have been shown.
 */
internal suspend fun <T> showSteps(
    onProgress: (ImportProgress) -> Unit, work: suspend (show: suspend (ImportProgress) -> Unit) -> T,
): T = coroutineScope {
    val steps = Channel<ImportProgress>(MAX_WAITING_STEPS)
    launch {
        for (progress in steps) {
            onProgress(progress)
            delay(progress.preparation.step.minDuration)
        }
    }
    work(steps::send).also { steps.close() }
}
