package com.zizocinema.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class XtreamValidationTest {
    @Test
    fun acceptsValidHttpAndHttpsAccounts() {
        assertNull(validateXtreamAccount(XtreamAccount("https://provider.example:8443", "user", "pass")))
        assertNull(validateXtreamAccount(XtreamAccount("http://192.0.2.10:8080/path", "user", "pass")))
    }

    @Test
    fun rejectsMissingCredentialsAndInvalidServers() {
        assertEquals("Identifiants Xtream manquants.",
            validateXtreamAccount(XtreamAccount("https://provider.example", "", "pass")))
        assertEquals("Le serveur Xtream doit utiliser HTTP ou HTTPS.",
            validateXtreamAccount(XtreamAccount("ftp://provider.example", "user", "pass")))
        assertEquals("Adresse du serveur Xtream invalide.",
            validateXtreamAccount(XtreamAccount("https:///missing-host", "user", "pass")))
    }

    @Test
    fun rejectsEmbeddedCredentialsAndOversizedValues() {
        assertEquals("Adresse du serveur Xtream invalide.",
            validateXtreamAccount(XtreamAccount("https://user:pass@provider.example", "user", "pass")))
        assertEquals("Identifiants Xtream trop longs.",
            validateXtreamAccount(XtreamAccount("https://provider.example", "u".repeat(257), "pass")))
    }
}
