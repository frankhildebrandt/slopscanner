package io.hildebrandt.slopscanner.route

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/**
 * Talks to the services for a single search. The search counts for the [limit] once, as soon as one of them has answered
 * well. So a search without a connection is free, even if the names on the map are known from an earlier one.
 */
internal class CountedWebClient(private val web: WebClient, private val limit: DailyLimit) : WebClient by web {
    private var isCounted = false

    override suspend fun fetch(address: String, form: String?, maxBytes: Int): WebAnswer {
        val answer = web.fetch(address, form, maxBytes)
        if (answer.status == OK && !isCounted) {
            isCounted = true
            withContext(Dispatchers.IO) { limit.add() }
        }
        return answer
    }
}
