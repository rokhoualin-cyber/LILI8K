package com.zizocinema.app

import java.net.MalformedURLException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkRetryTest {
    @Test
    fun retriesOnlyTransientHttpStatuses() {
        listOf(408, 425, 429, 500, 502, 503, 504).forEach {
            assertTrue(isRetryableNetworkHttpStatus(it))
        }
        listOf(400, 401, 403, 404, 405, 501).forEach {
            assertFalse(isRetryableNetworkHttpStatus(it))
        }
    }

    @Test
    fun classifiesTransportAndPermanentFailures() {
        assertTrue(isRetryableNetworkException(UnknownHostException("DNS")))
        assertTrue(isRetryableNetworkException(SocketTimeoutException("timeout")))
        assertFalse(isRetryableNetworkException(MalformedURLException("bad URL")))
        assertFalse(isRetryableNetworkException(SSLHandshakeException("TLS failure")))
        assertTrue(isRetryableNetworkException(TransientHttpStatusException(503, "HTTP 503")))
        assertFalse(isRetryableNetworkException(TransientHttpStatusException(401, "HTTP 401")))
    }

    @Test
    fun retriesTransientIoAndReturnsSuccessfulResult() {
        var attempts = 0
        val result = retryTransientNetworkRequest(retryDelayMillis = 0) {
            attempts++
            if (attempts < 3) throw SocketTimeoutException("temporary timeout")
            "catalogue"
        }
        assertEquals("catalogue", result)
        assertEquals(3, attempts)
    }

    @Test
    fun doesNotRetryPermanentHttpErrors() {
        var attempts = 0
        try {
            retryTransientNetworkRequest(retryDelayMillis = 0) {
                attempts++
                throw TransientHttpStatusException(401, "HTTP 401")
            }
        } catch (_: TransientHttpStatusException) {
            // Expected: authentication errors are permanent and must not be retried.
        }
        assertEquals(1, attempts)
    }
}
