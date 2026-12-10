package com.lili8k.app

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import android.util.Base64

private const val PIN_HASH_ITERATIONS = 150_000
private const val PIN_HASH_BITS = 256
private const val PIN_HASH_PREFIX = "pbkdf2-sha1"

internal fun hashParentalPin(pin: String): String {
    require(pin.length in 4..8 && pin.all(Char::isDigit)) { "Le code PIN doit contenir 4 à 8 chiffres." }
    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
    val hash = derivePinHash(pin, salt, PIN_HASH_ITERATIONS)
    return listOf(
        PIN_HASH_PREFIX,
        PIN_HASH_ITERATIONS.toString(),
        Base64.encodeToString(salt, Base64.NO_WRAP),
        Base64.encodeToString(hash, Base64.NO_WRAP)
    ).joinToString("$")
}

internal fun verifyParentalPin(pin: String, storedHash: String): Boolean {
    if (pin.length !in 4..8 || !pin.all(Char::isDigit)) return false
    if (!storedHash.startsWith("$PIN_HASH_PREFIX$")) {
        // Compatibility with the original unsalted SHA-256 hashes; callers upgrade on success.
        val legacy = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray(Charsets.UTF_8))
        val expected = runCatching {
            storedHash.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        }.getOrNull() ?: return false
        return MessageDigest.isEqual(legacy, expected)
    }
    val parts = storedHash.split("$")
    if (parts.size != 4 || parts[0] != PIN_HASH_PREFIX) return false
    val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..1_000_000 } ?: return false
    val salt = runCatching { Base64.decode(parts[2], Base64.NO_WRAP) }.getOrNull() ?: return false
    val expected = runCatching { Base64.decode(parts[3], Base64.NO_WRAP) }.getOrNull() ?: return false
    if (salt.size != 16 || expected.size != PIN_HASH_BITS / 8) return false
    val actual = runCatching { derivePinHash(pin, salt, iterations) }.getOrNull() ?: return false
    return MessageDigest.isEqual(actual, expected)
}

private fun derivePinHash(pin: String, salt: ByteArray, iterations: Int): ByteArray {
    val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, PIN_HASH_BITS)
    return try {
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(spec).encoded
    } finally {
        spec.clearPassword()
    }
}
