package com.zizocinema.app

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

    @Test fun connectionOnlyOutcomeIsNeverWorking() = runBlocking {
        val channels = listOf(
            channel("HTML", "http://example.com/a"),
            channel("ConnectedUnverified", "http://example.com/b"),
            channel("ClaimedHealthyNotPlayable", "http://example.com/c"),
            channel("Verified", "http://example.com/d")
        )
        val probe = object : ChannelProbe {
            override suspend fun test(url: String, config: ChannelTestConfig): ChannelProbeOutcome = when {
                url.endsWith("/a") -> ChannelProbeOutcome(false, httpCode = 200, reason = "HTML", connected = true, playbackVerified = false)
                url.endsWith("/b") -> ChannelProbeOutcome(false, unverified = true, httpCode = 200, reason = "format inconnu", connected = true, playbackVerified = false)
                url.endsWith("/c") -> ChannelProbeOutcome(true, connected = true, playbackVerified = false)
                else -> ChannelProbeOutcome(true, connected = true, playbackVerified = true)
            }
        }
        val reports = SmartChannelValidator.validate(channels, ChannelTestConfig(maxRetries = 0), probe)
        assertEquals(
            listOf(ChannelHealth.FAILED, ChannelHealth.UNVERIFIED, ChannelHealth.FAILED, ChannelHealth.WORKING),
            reports.map { it.health }
        )
        assertTrue(reports[0].connected)
        assertFalse(reports[0].playbackVerified)
        assertEquals(1, reports.count { it.health == ChannelHealth.WORKING })
    }

    @Test fun classifiesPlayablePayloadsAndPlaylistHelpers() {
        val ts = ByteArray(376).also { it[0] = 0x47; it[188] = 0x47 }
        assertEquals(StreamPayload.TS, classifyStreamPayload(ts, ts.size, "video/mp2t"))
        assertEquals(StreamPayload.TS, classifyStreamPayload(ts, ts.size, "text/plain"))
        val bomPlaylist = "\uFEFF#EXTM3U\n#EXTINF:4,\nseg.ts\n"
        assertEquals(StreamPayload.HLS, classifyStreamPayload(bomPlaylist.toByteArray(), bomPlaylist.toByteArray().size))
        assertEquals("seg.ts", firstPlaylistUri(bomPlaylist))
        val mp4 = ByteArray(16).also { "ftyp".toByteArray().copyInto(it, 4) }
        assertEquals(StreamPayload.MP4, classifyStreamPayload(mp4, mp4.size, "video/mp4"))
        val hls = "#EXTM3U\n#EXTINF:4,\nseg.ts\n".toByteArray()
        assertEquals(StreamPayload.HLS, classifyStreamPayload(hls, hls.size, "application/vnd.apple.mpegurl"))
        assertEquals(StreamPayload.EMPTY, classifyStreamPayload(ByteArray(0), 0))
        val html = "<!doctype html><html>login</html>".toByteArray()
        assertEquals(StreamPayload.HTML, classifyStreamPayload(html, html.size, "text/html"))
        assertEquals(StreamPayload.UNKNOWN, classifyStreamPayload(ByteArray(32) { 1 }, 32, "application/octet-stream"))
        assertEquals("seg.ts", firstPlaylistUri("#EXTM3U\n#EXTINF:4,\nseg.ts\n#EXT-X-ENDLIST"))
        assertEquals(
            "media.m3u8",
            firstPlaylistUriForTag("#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1000\nmedia.m3u8", "#EXT-X-STREAM-INF")
        )
        assertTrue(playlistIsEncrypted("#EXTM3U\n#EXT-X-KEY:METHOD=AES-128,URI=\"key\""))
        assertFalse(playlistIsEncrypted("#EXTM3U\n#EXT-X-KEY:METHOD=NONE"))
    }

    @Test fun reportKeepsResolvedUrlOnlyForPlayableLinks() = runBlocking {
        val channels = listOf(
            channel("Series", "xtream-series://42", type = "series"),
            channel("Live", "https://cdn.example/live/7.ts", type = "live")
        )
        val reports = SmartChannelValidator.validate(
            channels = channels,
            config = ChannelTestConfig(maxRetries = 0),
            probe = object : ChannelProbe {
                override suspend fun test(url: String, config: ChannelTestConfig) =
                    ChannelProbeOutcome(true, httpCode = 200, elapsedMs = 20, connected = true, playbackVerified = true)
            },
            resolveUrl = { if (it.streamUrl.startsWith("xtream-series://")) "https://cdn.example/series/42/e1.mp4" else it.streamUrl }
        )
        assertEquals("https://cdn.example/series/42/e1.mp4", reports[0].resolvedUrl)
        assertEquals("https://cdn.example/live/7.ts", reports[1].resolvedUrl)
        assertTrue(reports.all { it.playbackVerified && it.health == ChannelHealth.WORKING })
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
