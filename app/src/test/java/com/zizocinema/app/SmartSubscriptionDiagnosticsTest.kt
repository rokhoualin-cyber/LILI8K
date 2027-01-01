package com.zizocinema.app

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartSubscriptionDiagnosticsTest {
    private val item = SavedSubscription(
        name = "Test",
        type = "XTREAM",
        server = "http://provider.example:8080",
        username = "user",
        password = "secret",
        mac = ""
    )

    @Test fun friendlyMessageDistinguishesRealFailureKinds() {
        assertTrue(SmartSubscriptionCatalogLoader.friendlyMessage(IllegalStateException("HTTP 401 unauthorized")).contains("Authentification"))
        assertTrue(SmartSubscriptionCatalogLoader.friendlyMessage(IllegalStateException("HTTP 403 Forbidden")).contains("bloqué"))
        assertTrue(SmartSubscriptionCatalogLoader.friendlyMessage(IllegalStateException("Service Unavailable 503")).contains("503"))
        assertTrue(SmartSubscriptionCatalogLoader.friendlyMessage(java.net.SocketTimeoutException("Read timed out")).contains("Délai"))
        assertTrue(SmartSubscriptionCatalogLoader.friendlyMessage(java.net.UnknownHostException("Unable to resolve host")).contains("DNS"))
        assertTrue(SmartSubscriptionCatalogLoader.friendlyMessage(javax.net.ssl.SSLHandshakeException("certificate")).contains("TLS"))
        assertTrue(SmartSubscriptionCatalogLoader.friendlyMessage(IllegalStateException("Réponse JSON invalide")).contains("invalide"))
        assertTrue(SmartSubscriptionCatalogLoader.friendlyMessage(IllegalStateException("Abonnement expiré")).contains("expiré"))
    }

    @Test fun incompleteExpiryMetadataNeverBlocksSubscriptionOrChannelDiagnosis() {
        assertFalse(ZizoSmartEngine.subscriptionExpiryIsBlocking(null))
        assertFalse(ZizoSmartEngine.subscriptionExpiryIsBlocking(0L))
        assertFalse(ZizoSmartEngine.subscriptionExpiryIsBlocking(-1L))
        assertFalse(ZizoSmartEngine.subscriptionExpiryIsBlocking(9_999_999_999_999L))
    }

    @Test fun httpDirectLinksResolveToThemselvesWithoutNetwork() = runBlocking {
        val direct = M3uChannel("Direct", "https://cdn.example/live.ts", "Live", "")
        assertEquals("https://cdn.example/live.ts", SmartStreamLinkResolver.resolve(item, direct))
        val unsupported = M3uChannel("Unsupported", "rtmp://cdn.example/live", "Live", "")
        assertNull(SmartStreamLinkResolver.resolve(item, unsupported))
    }

    @Test fun xstreamUnsupportedSchemesAreNotReportedAsHealthy() {
        val replay = M3uChannel("Replay", "xtream-replay://stream-1", "Replay", "")
        val series = M3uChannel("Series", "xtream-series://12", "Series", "")
        assertFalse(isHttpStreamUrl(replay.streamUrl))
        assertFalse(isHttpStreamUrl(series.streamUrl))
    }

    @Test fun reportsKeepAllChannelsRegardlessOfCategory() = runBlocking {
        val channels = listOf(
            M3uChannel("Live", "http://example.com/live/1.ts", "News", ""),
            M3uChannel("Movie", "http://example.com/movie/2.mp4", "Films", ""),
            M3uChannel("Series", "stalker-series://abc", "Series", "")
        )
        val reports = SmartChannelValidator.validate(
            channels = channels,
            config = ChannelTestConfig(maxChannels = 2),
            probe = object : ChannelProbe {
                override suspend fun test(url: String, config: ChannelTestConfig) =
                    ChannelProbeOutcome(true, elapsedMs = 10)
            }
        )
        assertEquals(3, reports.size)
        assertEquals(listOf(ChannelCategory.LIVE, ChannelCategory.MOVIES, ChannelCategory.SERIES), reports.map { it.category })
        assertEquals(ChannelHealth.UNVERIFIED, reports[2].health)
    }
}
