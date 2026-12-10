package com.bookintok.chat.exchange

import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/**
 * Whether the exchange, as the API describes it right now, shows that [uid] did [event].
 * Clients announce events after changing the exchange through the API; announcing one that did
 * not happen (to send the other user a false notification) is ignored.
 */
fun AccessResult.Allowed.confirms(event: String, uid: String): Boolean = !blocked && when (event) {
    "created" -> status == "PENDING" && requester == uid
    "confirmed" -> uid in confirmedBy && (status == "PENDING" || status == "COMPLETED")
    "cancelled" -> status == "CANCELLED"
    "reopen_requested" -> status == "CANCELLED" && reopenRequestedBy == uid
    "reopen_accepted" -> status == "PENDING"
    "reopen_rejected" -> status == "CANCELLED" && reopenRequestedBy == null
    else -> false
}

/** Lets a user send the same exchange notification at most once per [window], so nobody can flood the other user. */
class EventThrottle(
    private val window: Duration = Duration.ofMinutes(1),
    private val now: () -> Instant = Instant::now,
) {
    private val lastSent = ConcurrentHashMap<Triple<Long, String, String>, Instant>()

    fun allow(exchangeId: Long, uid: String, event: String): Boolean {
        val at = now()
        var allowed = false
        lastSent.compute(Triple(exchangeId, uid, event)) { _, previous ->
            if (previous == null || !previous.plus(window).isAfter(at)) {
                allowed = true
                at
            } else {
                previous
            }
        }
        if (lastSent.size > MAX_ENTRIES) lastSent.entries.removeIf { !it.value.plus(window).isAfter(at) }
        return allowed
    }

    private companion object {
        const val MAX_ENTRIES = 10_000
    }
}
