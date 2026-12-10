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
}
