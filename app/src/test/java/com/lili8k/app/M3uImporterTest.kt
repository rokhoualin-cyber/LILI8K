package com.lili8k.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uImporterTest {
    @Test
    fun preservesCommasInChannelTitle() {
        val result = M3uImporter.parse(
            """#EXTM3U
#EXTINF:-1 tvg-name="News" group-title="Live",News, World
https://example.com/live.m3u8"""
        )

        assertEquals(1, result.channels.size)
        assertEquals("News, World", result.channels.single().name)
        assertEquals("Live", result.channels.single().group)
    }

    @Test
    fun usesTvgNameWhenDisplayTitleIsMissing() {
        val result = M3uImporter.parse(
            """#EXTM3U
#EXTINF:-1 tvg-name="Fallback Channel" group-title="News",
https://example.com/channel.m3u8"""
        )

        assertEquals("Fallback Channel", result.channels.single().name)
    }

    @Test
    fun separatesLiveMoviesAndSeriesCounts() {
        val result = M3uImporter.parse(
            """#EXTM3U
#EXTINF:-1 group-title="Live",World News
https://example.com/live.m3u8
#EXTINF:-1 group-title="Movies",A Film
https://example.com/movie.mp4
#EXTINF:-1 group-title="Series",Episode 1
https://example.com/episode.mp4"""
        )

        assertEquals(1, result.liveCount)
        assertEquals(1, result.movieCount)
        assertEquals(1, result.seriesCount)
        assertTrue(result.channels.size == 3)
    }
    @Test
    fun recognizesArabicMovieAndSeriesGroups() {
        val result = M3uImporter.parse(
            """#EXTM3U
#EXTINF:-1 group-title="أفلام",فيلم جديد
https://example.com/movie.mp4
#EXTINF:-1 group-title="مسلسلات",حلقة 1
https://example.com/episode.mp4"""
        )

        assertEquals(0, result.liveCount)
        assertEquals(1, result.movieCount)
        assertEquals(1, result.seriesCount)
    }

    @Test
    fun classifiesVODFromExplicitPlaylistTypeMetadata() {
        val result = M3uImporter.parse(
            """#EXTM3U
#EXTINF:-1 tvg-type="movie",Untitled Feature
https://example.com/a.mp4
#EXTINF:-1 content-type="series",Untitled Episode
https://example.com/b.mp4"""
        )

        assertEquals(1, result.movieCount)
        assertEquals(1, result.seriesCount)
        assertEquals("movie", result.channels[0].contentType)
        assertEquals("series", result.channels[1].contentType)
    }
    @Test
    fun acceptsUtf8BomBeforePlaylistHeader() {
        val result = M3uImporter.parse(
            "\uFEFF#EXTM3U\n#EXTINF:-1,Channel\nhttps://example.com/live.m3u8"
        )

        assertEquals("Channel", result.channels.single().name)
    }


    @Test
    fun parsesPlaylistFromBufferedReaderWithoutBuildingOneLargeString() {
        val reader = java.io.BufferedReader(java.io.StringReader(
            "\uFEFF#EXTM3U\n#EXTINF:-1 group-title=\"Films\",Film\nhttps://example.com/film.mp4"
        ))
        val result = M3uImporter.parse(reader)
        assertEquals(1, result.movieCount)
        assertEquals("Film", result.channels.single().name)
    }

    @Test
    fun acceptsPlaylistSizesAboveFormerFifteenMegabyteLimit() {
        assertTrue(M3uImporter.isPlaylistSizeAllowed(16L * 1024L * 1024L))
        assertTrue(M3uImporter.isPlaylistSizeAllowed(100L * 1024L * 1024L))
        assertTrue(!M3uImporter.isPlaylistSizeAllowed(129L * 1024L * 1024L))
    }

    @Test
    fun detectsHtmlByResponseBodyRatherThanHttpContentType() {
        assertTrue(isHtmlPlaylistDocument("<!DOCTYPE html><html>"))
        assertTrue(isHtmlPlaylistDocument("  <html lang=\"fr\">"))
        assertTrue(!isHtmlPlaylistDocument("#EXTM3U"))
        assertTrue(!isHtmlPlaylistDocument("#EXTINF:-1,Channel"))
    }

    @Test
    fun classifiesTurkishFilmAndSeriesGroups() {
        val result = M3uImporter.parse(
            """#EXTM3U
#EXTINF:-1 group-title="Filmler",Yeni Film
https://example.com/movie.mp4
#EXTINF:-1 group-title="Diziler",Bolum 1
https://example.com/episode.mp4"""
        )
        assertEquals(1, result.movieCount)
        assertEquals(1, result.seriesCount)
        assertEquals(0, result.liveCount)
    }

    @Test
    fun honorsTurkishPlaylistCharsetDeclarations() {
        assertEquals("ISO-8859-9", playlistCharset("audio/x-mpegurl; charset=ISO-8859-9").name())
        assertEquals(Charsets.UTF_8, playlistCharset("audio/x-mpegurl"))
    }

    @Test
    fun rejectsContentWithoutM3uHeader() {
        try {
            M3uImporter.parse("#EXTINF:-1,Channel\nhttps://example.com/live.m3u8")
            throw AssertionError("Expected invalid playlist to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("#EXTM3U"))
        }
    }

    @Test
    fun ignoresNonHttpEntriesAndRejectsPlaylistWithoutPlayableStreams() {
        try {
            M3uImporter.parse(
                """#EXTM3U
#EXTINF:-1,Unsupported
ftp://example.com/channel
#EXTINF:-1,Local file
file:///storage/channel.mp4"""
            )
            throw AssertionError("Expected playlist without HTTP streams to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("HTTP/HTTPS"))
        }
    }

    @Test
    fun resetsMetadataBetweenPlaylistEntries() {
        val result = M3uImporter.parse(
            """#EXTM3U
#EXTINF:-1 group-title="News" tvg-logo="https://example.com/news.png",News
https://example.com/news.m3u8
#EXTINF:-1,Second channel
https://example.com/second.m3u8"""
        )

        assertEquals("News", result.channels[0].group)
        assertEquals("https://example.com/news.png", result.channels[0].logo)
        assertEquals("", result.channels[1].group)
        assertEquals("", result.channels[1].logo)
    }


    @Test
    fun trimsWhitespaceAroundPlaylistUrlBeforeOpeningConnection() {
        assertEquals(
            "https://example.com/list.m3u",
            M3uImporter.normalizePlaylistUrl("  https://example.com/list.m3u  ")
        )
    }

    @Test
    fun resolvesRelativePlaylistEntriesAgainstTheFinalPlaylistUrl() {
        assertEquals("https://cdn.example.net/live/channel.ts", M3uImporter.resolvePlaylistEntryUrl(
            "https://cdn.example.net/lists/main.m3u", "../live/channel.ts"
        ))
        assertEquals("https://origin.example.net/live/channel.ts", M3uImporter.resolvePlaylistEntryUrl(
            "https://origin.example.net/lists/main.m3u", "/live/channel.ts"
        ))
    }

    @Test
    fun rejectsUnsafeOrUnresolvablePlaylistEntries() {
        assertEquals(null, M3uImporter.resolvePlaylistEntryUrl("https://origin.example.net/list.m3u", "http://insecure.example.net/channel.ts"))
        assertEquals(null, M3uImporter.resolvePlaylistEntryUrl(null, "relative/channel.ts"))
        assertEquals(null, M3uImporter.resolvePlaylistEntryUrl("https://origin.example.net/list.m3u", "ftp://origin.example.net/channel.ts"))
    }

    @Test
    fun parsesRelativePlaylistEntriesUsingTheirPlaylistUrl() {
        val result = M3uImporter.parse(java.io.BufferedReader(java.io.StringReader(
            """#EXTM3U
#EXTINF:-1,Channel
../live/channel.ts"""
        )), "https://origin.example.net/lists/main.m3u")
        assertEquals("https://origin.example.net/live/channel.ts", result.channels.single().streamUrl)
    }

    @Test
    fun allowsSafeCrossHostPlaylistRedirectsWithoutHttpsDowngrade() {
        assertTrue(M3uImporter.isSafePlaylistRedirect(
            "https://example.com/list.m3u?token=secret",
            "https://cdn.example.net/list.m3u?sig=temporary"
        ))
        assertTrue(M3uImporter.isSafePlaylistRedirect(
            "https://example.com/list.m3u",
            "https://example.com:443/redirected.m3u"
        ))
        assertTrue(!M3uImporter.isSafePlaylistRedirect(
            "https://example.com/list.m3u",
            "http://cdn.example.net/list.m3u"
        ))
        assertTrue(!M3uImporter.isSafePlaylistRedirect(
            "https://example.com/list.m3u",
            "ftp://cdn.example.net/list.m3u"
        ))
        assertTrue(!M3uImporter.isSafePlaylistRedirect(
            "https://example.com/list.m3u",
            "https://user:pass@cdn.example.net/list.m3u"
        ))
    }
    @Test
    fun retriesRateLimitsAndTransientServerErrorsButNotPermanentClientErrors() {
        listOf(408, 425, 429, 500, 502, 503, 504).forEach { status ->
            assertTrue(isRetryablePlaylistHttpError("Le serveur a répondu HTTP $status"))
        }
        listOf(400, 401, 403, 404, 501).forEach { status ->
            assertTrue(!isRetryablePlaylistHttpError("Le serveur a répondu HTTP $status"))
        }
    }

    @Test
    fun rejectsNonHttpPlaylistUrlBeforeOpeningConnection() {
        try {
            M3uImporter.downloadAndParse("file:///tmp/playlist.m3u")
            throw AssertionError("Expected unsupported URL scheme to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("http://"))
        }
    }

}
