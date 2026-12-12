package com.lili8k.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackDiagnosticsTest {
    @Test fun reportsUnauthorizedCredentials() {
        assertEquals(
            "HTTP 401 : identifiants refusés ou lien de lecture non autorisé par le fournisseur.",
            playbackHttpStatusMessage(401)
        )
    }

    @Test fun distinguishesForbiddenAndMissingStreams() {
        assertEquals(
            "HTTP 403 : accès au flux refusé par le fournisseur.",
            playbackHttpStatusMessage(403)
        )
        assertEquals(
            "HTTP 404 : flux introuvable ou adresse de lecture expirée.",
            playbackHttpStatusMessage(404)
        )
    }

    @Test fun identifiesRateLimitAndServerFailures() {
        assertEquals(
            "HTTP 429 : trop de demandes. Réessayez plus tard.",
            playbackHttpStatusMessage(429)
        )
        assertEquals(
            "HTTP 503 : erreur temporaire du serveur IPTV.",
            playbackHttpStatusMessage(503)
        )
    }

    @Test fun retainsUnknownHttpStatusCode() {
        assertEquals(
            "Erreur HTTP 418 pendant la lecture. Vérifiez le flux auprès du fournisseur.",
            playbackHttpStatusMessage(418)
        )
    }
}
