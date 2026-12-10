package com.bookintok.chat.exchange

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExchangeEventsTest {

    private val pending = AccessResult.Allowed(open = true, participants = setOf("ana", "luis"), requester = "luis")
    private val cancelled = pending.copy(open = false, status = "CANCELLED")

    @Test
    fun `only events that match the exchange's current state are notified`() {
        assertTrue(pending.confirms("created", "luis"))
        assertFalse(pending.confirms("created", "ana"))

        assertFalse(pending.confirms("confirmed", "ana"))
        assertTrue(pending.copy(confirmedBy = setOf("ana")).confirms("confirmed", "ana"))

        assertFalse(pending.confirms("cancelled", "ana"))
        assertTrue(cancelled.confirms("cancelled", "ana"))

        assertFalse(cancelled.confirms("reopen_requested", "ana"))
        assertTrue(cancelled.copy(reopenRequestedBy = "ana").confirms("reopen_requested", "ana"))
        assertFalse(cancelled.copy(reopenRequestedBy = "ana").confirms("reopen_rejected", "luis"))
        assertTrue(cancelled.confirms("reopen_rejected", "luis"))

        assertFalse(pending.confirms("something_else", "ana"))
    }

    @Test
    fun `nothing is notified between users who blocked each other`() {
        assertFalse(cancelled.copy(blocked = true).confirms("cancelled", "ana"))
    }

    @Test
    fun `the same event can be notified once a minute`() {
        var now = Instant.parse("2026-12-11T10:00:00Z")
        val throttle = EventThrottle(Duration.ofMinutes(1)) { now }

        assertTrue(throttle.allow(1, "ana", "confirmed"))
        assertFalse(throttle.allow(1, "ana", "confirmed"))
        assertTrue(throttle.allow(1, "ana", "cancelled"))
        assertTrue(throttle.allow(1, "luis", "confirmed"))

        now = now.plusSeconds(60)
        assertTrue(throttle.allow(1, "ana", "confirmed"))
    }
}
