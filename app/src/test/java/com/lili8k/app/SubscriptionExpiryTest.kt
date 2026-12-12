package com.lili8k.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class SubscriptionExpiryTest {
    @Test
    fun missingOrUnknownExpiryIsAccepted() {
        val now = System.currentTimeMillis()
        assertFalse(isKnownSubscriptionExpired(null, now))
        assertFalse(isKnownSubscriptionExpired("", now))
        assertFalse(isKnownSubscriptionExpired("0", now))
        assertFalse(isKnownSubscriptionExpired("unknown", now))
    }

    @Test
    fun malformedOrPartiallyParsedCalendarExpiryIsAcceptedAsUnknown() {
        val now = System.currentTimeMillis()
        assertFalse(isKnownSubscriptionExpired("2026-02-30", now))
        assertFalse(isKnownSubscriptionExpired("2026-01-01-extra", now))
        assertFalse(isKnownSubscriptionExpired("2026/01/01", now))
    }

    @Test
    fun pastEpochExpiryIsExpiredAndFutureEpochIsAccepted() {
        val now = 1_800_000_000_000L
        assertTrue(isKnownSubscriptionExpired(((now / 1000) - 60).toString(), now))
        assertFalse(isKnownSubscriptionExpired(((now / 1000) + 60).toString(), now))
    }

    @Test
    fun overflowingEpochSecondsAreTreatedAsUnknownRatherThanExpired() {
        assertFalse(isKnownSubscriptionExpired(Long.MAX_VALUE.toString(), 1_800_000_000_000L))
    }

    @Test
    fun pastCalendarDateIsExpiredAndCurrentDateRemainsValidUntilEndOfDay() {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = format.format(java.util.Date())
        val yesterday = format.format(java.util.Date(System.currentTimeMillis() - 2L * 24 * 60 * 60 * 1000))
        assertFalse(isKnownSubscriptionExpired(today, System.currentTimeMillis()))
        assertTrue(isKnownSubscriptionExpired(yesterday, System.currentTimeMillis()))
    }
}
