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
    fun acceptsUtf8BomBeforePlaylistHeader() {
        val result = M3uImporter.parse(
            "\uFEFF#EXTM3U\n#EXTINF:-1,Channel\nhttps://example.com/live.m3u8"
        )

        assertEquals("Channel", result.channels.single().name)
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

}
