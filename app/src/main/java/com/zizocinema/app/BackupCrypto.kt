package com.zizocinema.app

import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import com.google.common.io.BaseEncoding
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Portable password-based encryption for backup files. */
internal object BackupCrypto {
    private const val PREFIX = "ZIZOCINEMA_ENCRYPTED_V1:"
    private const val ITERATIONS = 210_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
    private val aad = "ZIZOCINEMA_BACKUP_V1".toByteArray(StandardCharsets.UTF_8)

    fun encrypt(plainText: String, password: CharArray): String {
        try {
            require(password.size >= 10) { "Le mot de passe doit contenir au moins 10 caractères." }
            val random = SecureRandom()
            val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
            val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(aad)
            val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            return PREFIX + BaseEncoding.base64().encode(salt + nonce + encrypted)
        } finally {
            password.fill('\u0000')
        }
    }

    fun decrypt(encoded: String, password: CharArray): String {
        try {
            require(password.size >= 10) { "Mot de passe invalide." }
            require(encoded.startsWith(PREFIX)) { "Format de sauvegarde chiffrée non reconnu." }
            val payload = try {
                BaseEncoding.base64().decode(encoded.removePrefix(PREFIX))
            } catch (_: IllegalArgumentException) {
                throw IllegalArgumentException("Fichier de sauvegarde chiffrée invalide.")
            }
            require(payload.size > SALT_BYTES + NONCE_BYTES + 16) { "Fichier de sauvegarde chiffrée incomplet." }
            val salt = payload.copyOfRange(0, SALT_BYTES)
            val nonce = payload.copyOfRange(SALT_BYTES, SALT_BYTES + NONCE_BYTES)
            val ciphertext = payload.copyOfRange(SALT_BYTES + NONCE_BYTES, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(aad)
            return try {
                String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
            } catch (_: AEADBadTagException) {
                throw IllegalArgumentException("Mot de passe incorrect ou fichier modifié.")
            }
        } finally {
            password.fill('\u0000')
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_BITS)
        return try {
            val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            try {
                SecretKeySpec(keyBytes, "AES")
            } finally {
                keyBytes.fill(0)
            }
        } finally {
            spec.clearPassword()
        }
    }
}
