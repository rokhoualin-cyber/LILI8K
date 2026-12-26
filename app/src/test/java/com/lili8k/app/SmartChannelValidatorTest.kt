package com.lili8k.app

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class SmartChannelValidatorTest {
    private fun channel(name: String, url: String, type: String = "", group: String = "") =
        M3uChannel(name, url, group, "", contentType = type)

    @Test fun detectsAllCategoriesFromMetadataUrlAndGroup() {
        assertEquals(ChannelCategory.LIVE, detectChannelCategory(channel("News", "http://example.com/live/u/p/1.ts")))
        assertEquals(ChannelCategory.LIVE, detectChannelCategory(channel("News", "stalker-channel://abc")))
        assertEquals(ChannelCategory.MOVIES, detectChannelCategory(channel("Film", "http://example.com/movie/u/p/1.mp4")))
        assertEquals(ChannelCategory.MOVIES, detectChannelCategory(channel("VOD", "stalker-vod://abc")))
        assertEquals(ChannelCategory.MOVIES, detectChannelCategory(channel("Film", "http://example.com/a.mp4", group = "Films")))
        assertEquals(ChannelCategory.SERIES, detectChannelCategory(channel("Show", "xtream-series://42")))
        assertEquals(ChannelCategory.SERIES, detectChannelCategory(channel("Show", "stalker-series://abc")))
        assertEquals(ChannelCategory.SERIES, detectChannelCategory(channel("Show", "http://example.com/a.mp4", type = "series")))
        assertEquals(ChannelCategory.LIVE, detectChannelCategory(channel("Unknown", "https://example.com/whatever", group = "Divers")))
    }

    @Test fun onlyHttpAndHttpsAreDirectlyTestable() {
        assertTrue(isHttpStreamUrl("http://example.com/live.ts"))
        assertTrue(isHttpStreamUrl("https://example.com/live.m3u8?token=1"))
        assertFalse(isHttpStreamUrl("stalker-channel://abc"))
        assertFalse(isHttpStreamUrl("xtream-series://42"))
        assertFalse(isHttpStreamUrl("xtream-replay://7"))
        assertFalse(isHttpStreamUrl("rtmp://example.com/live"))
        assertFalse(isHttpStreamUrl("file:///etc/passwd"))
        assertFalse(isHttpStreamUrl(""))
        assertFalse(isHttpStreamUrl("not a url"))
    }

    @Test fun classifiesRealNetworkErrors() {
        val config = ChannelTestConfig()
        val dns = classifyProbeException(UnknownHostException("Unable to resolve host"), config)
        assertFalse(dns.healthy)
        assertFalse(dns.transient)
        assertTrue(dns.reason.contains("DNS"))
        val timeout = classifyProbeException(SocketTimeoutException("Read timed out"), config)
        assertFalse(timeout.healthy)
        assertTrue(timeout.transient)
        assertTrue(timeout.reason.contains("Délai"))
        val tls = classifyProbeException(javax.net.ssl.SSLHandshakeException("certificate"), config)
        assertFalse(tls.transient)
        assertTrue(tls.reason.contains("TLS"))
    }

    @Test fun validatePreservesAllChannelsAndClassifiesHealth() = runBlocking {
        val channels = listOf(
            channel("Live one", "http://example.com/1.m3u8", type = "live"),
            channel("Film one", "http://example.com/movie/2.mp4", group = "Films"),
            channel("Series one", "xtream-series://42"),
            channel("Broken", "http://example.com/movie/4.mp4", group = "Films"),
            channel("Transient", "http://example.com/5.ts", type = "live"),
            channel("Slow", "http://example.com/6.m3u8", type = "live")
        )
        val calls = ConcurrentHashMap<String, AtomicInteger>()
        val probe = object : ChannelProbe {
            override suspend fun test(url: String, config: ChannelTestConfig): ChannelProbeOutcome {
                val hit = calls.computeIfAbsent(url) { AtomicInteger() }.incrementAndGet()
                return when {
                    url.endsWith("/2.mp4") -> ChannelProbeOutcome(true, elapsedMs = 80)
                    url.endsWith("/4.mp4") -> ChannelProbeOutcome(false, httpCode = 404, reason = "HTTP 404", transient = false)
                    url.endsWith("/5.ts") -> {
                        if (hit == 1) ChannelProbeOutcome(false, reason = "timeout", transient = true)
                        else ChannelProbeOutcome(true, elapsedMs = 50)
                    }
                    url.endsWith("/6.m3u8") -> ChannelProbeOutcome(true, slow = true, elapsedMs = 9000)
                    else -> ChannelProbeOutcome(true, elapsedMs = 40)
                }
            }
        }
        val progress = mutableListOf<Pair<Int, Int>>()
        val reports = SmartChannelValidator.validate(
            channels = channels,
            config = ChannelTestConfig(maxConcurrency = 3, maxRetries = 1, retryDelayMs = 1),
            probe = probe,
            resolveUrl = { if (it.streamUrl.startsWith("xtream-series://")) "http://example.com/series/3.m3u8" else it.streamUrl },
            onProgress = { done, total, _ -> progress += done to total }
        )
        assertEquals(channels.size, reports.size)
        assertEquals(channels.map { it.name }, reports.map { it.channel.name })
        assertEquals(ChannelHealth.WORKING, reports[0].health)
        assertEquals(ChannelHealth.WORKING, reports[1].health)
        assertEquals(ChannelCategory.MOVIES, reports[1].category)
        assertEquals(ChannelHealth.WORKING, reports[2].health)
        assertEquals(ChannelHealth.FAILED, reports[3].health)
        assertEquals(1, calls["http://example.com/movie/4.mp4"]!!.get())
        assertEquals(ChannelHealth.WORKING, reports[4].health)
        assertEquals(2, reports[4].attempts)
        assertEquals(ChannelHealth.SLOW, reports[5].health)
        assertEquals(1, calls["http://example.com/movie/4.mp4"]!!.get())
        assertEquals(ChannelTestSummary(6, 4, 1, 1, 0), SmartChannelValidator.summarize(reports))
        assertEquals((1..6).toList(), progress.map { it.first })
        assertTrue(progress.all { it.second == 6 })
    }

    @Test fun maxChannelsLeavesRemainingVisibleAsUnverified() = runBlocking {
        val channels = (1..5).map { channel("C$it", "http://example.com/$it.ts") }
        val tested = AtomicInteger()
        val probe = object : ChannelProbe {
            override suspend fun test(url: String, config: ChannelTestConfig): ChannelProbeOutcome {
                tested.incrementAndGet()
                return ChannelProbeOutcome(true)
            }
        }
        val reports = SmartChannelValidator.validate(channels, ChannelTestConfig(maxChannels = 3), probe)
        assertEquals(5, reports.size)
        assertEquals(3, tested.get())
        assertEquals(listOf(ChannelHealth.WORKING, ChannelHealth.WORKING, ChannelHealth.WORKING, ChannelHealth.UNVERIFIED, ChannelHealth.UNVERIFIED), reports.map { it.health })
        assertEquals(2, SmartChannelValidator.summarize(reports).unverified)
    }

    @Test fun unresolvedAndUnsupportedSchemesAreUnverifiedNotFailed() = runBlocking {
        val channels = listOf(
            channel("Portal", "stalker-channel://abc"),
            channel("Direct", "rtmp://example.com/live")
        )
        val reports = SmartChannelValidator.validate(
            channels,
            probe = object : ChannelProbe {
                override suspend fun test(url: String, config: ChannelTestConfig): ChannelProbeOutcome = error("must not probe")
            },
            resolveUrl = { null }
        )
        assertTrue(reports.all { it.health == ChannelHealth.UNVERIFIED })
        assertTrue(reports.all { it.reason.isNotBlank() })
    }

    @Test fun enforcesBoundedConcurrencyForLargeLists() = runBlocking {
        val channels = (1..24).map { channel("C$it", "http://example.com/live/$it.ts") }
        val active = AtomicInteger()
        val peak = AtomicInteger()
        val probe = object : ChannelProbe {
            override suspend fun test(url: String, config: ChannelTestConfig): ChannelProbeOutcome {
                val current = active.incrementAndGet()
                peak.accumulateAndGet(current) { a, b -> maxOf(a, b) }
                delay(8)
                active.decrementAndGet()
                return ChannelProbeOutcome(true)
            }
        }
        val reports = SmartChannelValidator.validate(channels, ChannelTestConfig(maxConcurrency = 3, maxRetries = 0), probe)
        assertEquals(24, reports.size)
        assertTrue(reports.all { it.health == ChannelHealth.WORKING })
        assertTrue("peak=$peak", peak.get() in 1..3)
    }

    @Test fun classifyHttpStatusErrorsWithoutTreatingThemAsExpiry() {
        val status = ChannelProbeOutcome(false, httpCode = 503, reason = "Erreur serveur temporaire HTTP 503.", transient = true)
        assertFalse(status.healthy)
        assertTrue(status.transient)
        assertTrue(SmartSubscriptionDiagnostic.isAuthenticationFailure(IllegalStateException("HTTP 401 unauthorized")))
        assertTrue(SmartSubscriptionDiagnostic.isAuthenticationFailure(IllegalStateException("Authentification refusée")))
        assertFalse(SmartSubscriptionDiagnostic.isAuthenticationFailure(SocketTimeoutException("timeout")))
        assertEquals(403, SmartSubscriptionDiagnostic.extractHttpCode(IllegalStateException("HTTP 403 forfait")))
        assertEquals(null, SmartSubscriptionDiagnostic.extractHttpCode(SocketTimeoutException("timeout")))
    }
}
