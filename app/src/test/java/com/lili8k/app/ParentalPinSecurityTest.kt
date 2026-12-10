package com.lili8k.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class ParentalPinSecurityTest {
    @Test
    fun hashesAreSaltedAndVerifyCorrectPin() {
        val first = hashParentalPin("1234")
        val second = hashParentalPin("1234")
        assertNotEquals(first, second)
        assertTrue(verifyParentalPin("1234", first))
        assertFalse(verifyParentalPin("1235", first))
    }

    @Test
    fun verifiesLegacySha256AndSupportsUpgrade() {
        val legacy = MessageDigest.getInstance("SHA-256")
            .digest("2580".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertTrue(verifyParentalPin("2580", legacy))
        assertFalse(verifyParentalPin("2581", legacy))
        val upgraded = hashParentalPin("2580")
        assertTrue(verifyParentalPin("2580", upgraded))
    }

    @Test
    fun rejectsMalformedHashesAndInvalidPins() {
        assertFalse(verifyParentalPin("1234", listOf("pbkdf2-sha1", "bad", "format").joinToString('))
        assertFalse(verifyParentalPin("12", hashParentalPin("1234")))
        assertFalse(verifyParentalPin("12a4", hashParentalPin("1234")))
    }
}
.toString())))
        assertFalse(verifyParentalPin("12", hashParentalPin("1234")))
        assertFalse(verifyParentalPin("12a4", hashParentalPin("1234")))
    }
}
