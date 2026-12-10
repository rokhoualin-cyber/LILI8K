package com.lili8k.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubscriptionValidationTest {
    @Test
    fun acceptsValidM3uHttpAndHttpsUrls() {
        assertNull(validateSubscriptionFields("M3U", "Playlist", "https://example.com/list.m3u", "", "", ""))
        assertNull(validateSubscriptionFields("M3U", "Playlist", "http://example.com/list.m3u", "", "", ""))
    }

    @Test
    fun rejectsUnsupportedSchemesAndEmbeddedCredentials() {
        assertEquals(
            "L'adresse doit commencer par http:// ou https://.",
            validateSubscriptionFields("M3U", "Playlist", "file:///tmp/list.m3u", "", "", "")
        )
        assertEquals(
            "Adresse du serveur invalide. Vérifiez le nom d'hôte et le port.",
            validateSubscriptionFields("M3U", "Playlist", "https://user:pass@example.com/list.m3u", "", "", "")
        )
    }

    @Test
    fun rejectsInvalidPortsAndAcceptsValidExplicitPort() {
        assertNull(validateSubscriptionFields("M3U", "Playlist", "https://example.com:65535/list.m3u", "", "", ""))
        assertEquals(
            "Adresse du serveur invalide. Vérifiez le nom d'hôte et le port.",
            validateSubscriptionFields("M3U", "Playlist", "https://example.com:0/list.m3u", "", "", "")
        )
        assertEquals(
            "Adresse du serveur invalide. Vérifiez le nom d'hôte et le port.",
            validateSubscriptionFields("M3U", "Playlist", "https://example.com:65536/list.m3u", "", "", "")
        )
    }

    @Test
    fun validatesStalkerPortalAsAnHttpUrlWithoutEmbeddedCredentials() {
        assertNull(validateStalkerAccount(StalkerAccount("https://portal.example.com", "00:1A:79:12:34:56")))
        assertEquals(
            "Adresse du serveur invalide. Vérifiez le nom d'hôte et le port.",
            validateStalkerAccount(StalkerAccount("https://user:pass@portal.example.com", "00:1A:79:12:34:56"))
        )
        assertEquals(
            "Adresse invalide. Vérifiez le lien du serveur.",
            validateStalkerAccount(StalkerAccount("https://", "00:1A:79:12:34:56"))
        )
    }

    @Test
    fun validatesXtreamCredentialsAndStalkerMac() {
        assertEquals(
            "Saisissez le mot de passe Xtream.",
            validateSubscriptionFields("XTREAM", "Compte", "https://example.com", "user", "", "")
        )
        assertNull(validateSubscriptionFields("STALKER", "Portail", "https://example.com", "", "", "00:1A:79:12:34:56"))
        assertEquals(
            "Adresse MAC invalide. Format attendu : 00:1A:79:XX:XX:XX.",
            validateSubscriptionFields("STALKER", "Portail", "https://example.com", "", "", "invalid")
        )
    }
}
