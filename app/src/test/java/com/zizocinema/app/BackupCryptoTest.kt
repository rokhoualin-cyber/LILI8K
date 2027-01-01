package com.zizocinema.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {
    @Test
    fun encryptsAndRestoresUtf8Backup() {
        val original = """{"format":"ZIZOCINEMA_BACKUP","subscriptions":[{"name":"قناة"}]}"""
        val encrypted = BackupCrypto.encrypt(original, "StrongPass123".toCharArray())
        assertTrue(encrypted.startsWith("ZIZOCINEMA_ENCRYPTED_V1:"))
        assertNotEquals(original, encrypted)
        assertEquals(original, BackupCrypto.decrypt(encrypted, "StrongPass123".toCharArray()))
    }

    @Test
    fun usesFreshSaltAndNonceForEachBackup() {
        val first = BackupCrypto.encrypt("backup", "StrongPass123".toCharArray())
        val second = BackupCrypto.encrypt("backup", "StrongPass123".toCharArray())
        assertNotEquals(first, second)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsWrongPassword() {
        val encrypted = BackupCrypto.encrypt("backup", "StrongPass123".toCharArray())
        BackupCrypto.decrypt(encrypted, "WrongPass123".toCharArray())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsShortPassword() {
        BackupCrypto.encrypt("backup", "short".toCharArray())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsModifiedCiphertext() {
        val encrypted = BackupCrypto.encrypt("backup", "StrongPass123".toCharArray())
        val changed = encrypted.dropLast(2) + "AA"
        BackupCrypto.decrypt(changed, "StrongPass123".toCharArray())
    }
}
