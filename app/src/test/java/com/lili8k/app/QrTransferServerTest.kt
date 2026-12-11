package com.lili8k.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrTransferServerTest {
    @Test
    fun acceptsSmallFormPayloads() {
        assertTrue(isQrPayloadSizeAllowed(1))
        assertTrue(isQrPayloadSizeAllowed(2048))
        assertTrue(isQrPayloadSizeAllowed(16_384))
    }

    @Test
    fun rejectsEmptyNegativeAndOversizedPayloads() {
        assertFalse(isQrPayloadSizeAllowed(0))
        assertFalse(isQrPayloadSizeAllowed(-1))
        assertFalse(isQrPayloadSizeAllowed(16_385))
        assertFalse(isQrPayloadSizeAllowed(Long.MAX_VALUE))
    }
    @Test
    fun qrTokenExpiresAfterThirtyMinutesAndRejectsClockRollback() {
        assertTrue(isQrTokenWithinLifetime(1_000L, 1_000L))
        assertTrue(isQrTokenWithinLifetime(1_000L, 1_000L + QR_TOKEN_LIFETIME_MILLIS - 1))
        assertFalse(isQrTokenWithinLifetime(1_000L, 1_000L + QR_TOKEN_LIFETIME_MILLIS))
        assertFalse(isQrTokenWithinLifetime(2_000L, 1_999L))
    }

    @Test
    fun qrTokenCanBeConsumedOnlyOnce() {
        val used = java.util.concurrent.atomic.AtomicBoolean(false)
        assertTrue(consumeQrToken(used))
        assertFalse(consumeQrToken(used))
    }

    @Test
    fun concurrentQrSubmissionsAllowOnlyOneWinner() {
        val used = java.util.concurrent.atomic.AtomicBoolean(false)
        val start = java.util.concurrent.CountDownLatch(1)
        val winners = java.util.concurrent.atomic.AtomicInteger(0)
        val workers = List(12) {
            Thread {
                start.await()
                if (consumeQrToken(used)) winners.incrementAndGet()
            }.apply { start() }
        }
        start.countDown()
        workers.forEach { it.join() }
        assertTrue(winners.get() == 1)
    }

}
