package io.hildebrandt.slopscanner.stay

/** Lets iOS notify the user near a place. It is written in Swift, where the texts for the user are. */
interface PlaceNotifier {
    /** Replaces everything that has been watched for until now. */
    fun watch(reminders: List<StayReminder>)
}

/** Makes a [notifier] available to the core. */
internal class NotifyingWatcher(private val notifier: PlaceNotifier) : PlaceWatcher {
    override suspend fun watch(reminders: List<StayReminder>) = notifier.watch(reminders)
}
