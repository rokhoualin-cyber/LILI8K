package com.zizocinema.app

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class NetworkResponseReaderTest {
    @Test
    fun defaultApiResponseLimitSupportsCatalogsLargerThanSixteenMegabytes() {
        assertEquals(64 * 1024 * 1024, MAX_API_RESPONSE_BYTES)
    }

    @Test
    fun readsUtf8WithinLimit() {
        val result = readLimitedUtf8(ByteArrayInputStream("chaîne العربية".toByteArray(Charsets.UTF_8)), 64)
        assertEquals("chaîne العربية", result)
    }

    @Test
    fun acceptsResponseExactlyAtLimit() {
        val bytes = ByteArray(8) { 'a'.code.toByte() }
        assertEquals("aaaaaaaa", readLimitedUtf8(ByteArrayInputStream(bytes), 8))
    }

    @Test
    fun rejectsResponseLargerThanLimit() {
        val bytes = ByteArray(9) { 'a'.code.toByte() }
        assertThrows(IllegalStateException::class.java) {
            readLimitedUtf8(ByteArrayInputStream(bytes), 8)
        }
    }

    @Test
    fun rejectsNonPositiveLimit() {
        assertThrows(IllegalArgumentException::class.java) {
            readLimitedUtf8(ByteArrayInputStream(byteArrayOf()), 0)
        }
    }
    @Test
    fun enforcesByteLimitForMultibyteUtf8Characters() {
        val bytes = "ééé".toByteArray(Charsets.UTF_8)
        assertEquals("éé", readLimitedUtf8(ByteArrayInputStream(bytes.copyOfRange(0, 4)), 4))
        assertThrows(IllegalStateException::class.java) {
            readLimitedUtf8(ByteArrayInputStream(bytes), 5)
        }
    }

    @Test
    fun readsAnEmptyResponseWhenLimitIsPositive() {
        assertEquals("", readLimitedUtf8(ByteArrayInputStream(byteArrayOf()), 1))
    }

}
