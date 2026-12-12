package com.lili8k.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentCategoryFilterTest {
    @Test
    fun detectsKidsContentInFrenchAndArabic() {
        assertTrue(isKidsContent(M3uChannel("Cartoon Network", "https://example.com/1", "Kids", "")))
        assertTrue(isKidsContent(M3uChannel("قناة أطفال", "https://example.com/2", "أطفال", "")))
        assertTrue(isKidsContent(M3uChannel("طيور الجنة", "https://example.com/3", "أناشيد", "")))
    }

    @Test
    fun detectsSportContentInFrenchAndArabic() {
        assertTrue(isSportContent(M3uChannel("beIN Sports", "https://example.com/4", "Football", "")))
        assertTrue(isSportContent(M3uChannel("قناة الرياضة", "https://example.com/5", "كرة القدم", "")))
        assertTrue(isSportContent(M3uChannel("تنس", "https://example.com/6", "رياضة", "")))
    }

    @Test
    fun doesNotClassifyOrdinaryNewsAsKidsOrSport() {
        val news = M3uChannel("France Info", "https://example.com/7", "Actualités", "")
        assertFalse(isKidsContent(news))
        assertFalse(isSportContent(news))
    }
    @Test
    fun streamingShortcutMatchesOnlyNamedPlaylistMetadata() {
        val netflix = M3uChannel("Netflix Action", "https://example.com/8", "Films", "")
        val disney = M3uChannel("The Lion King", "https://example.com/9", "Disney+", "")
        val ordinary = M3uChannel("The Matrix", "https://example.com/10", "Sci-Fi", "")

        assertTrue(isPlatformCatalogMatch(netflix, "NETFLIX"))
        assertTrue(isPlatformCatalogMatch(disney, "DISNEY+"))
        assertFalse(isPlatformCatalogMatch(ordinary, "NETFLIX"))
        assertFalse(isPlatformCatalogMatch(ordinary, "DISNEY+"))
    }

    @Test
    fun homeSportRowContainsOnlySportChannels() {
        val channels = listOf(
            M3uChannel("beIN Sports", "https://example.com/sport", "Football", ""),
            M3uChannel("Cartoon Network", "https://example.com/kids", "Kids", ""),
            M3uChannel("France Info", "https://example.com/news", "Actualités", "")
        )
        assertEquals(
            listOf("beIN Sports"),
            filterHomeSection(channels, "SPORT", false).map { it.name }
        )
    }

    @Test
    fun homeKidsRowContainsOnlyKidsChannels() {
        val channels = listOf(
            M3uChannel("beIN Sports", "https://example.com/sport", "Football", ""),
            M3uChannel("Cartoon Network", "https://example.com/kids", "Kids", ""),
            M3uChannel("France Info", "https://example.com/news", "Actualités", "")
        )
        assertEquals(
            listOf("Cartoon Network"),
            filterHomeSection(channels, "KIDS", false).map { it.name }
        )
    }

    @Test
    fun homeSectionKeepsAdultChannelsVisibleAndProtectsPlaybackSeparately() {
        val channels = listOf(
            M3uChannel("XXX Sport", "https://example.com/adult", "Sport 18+", ""),
            M3uChannel("beIN Sports", "https://example.com/sport", "Football", "")
        )
        assertEquals(
            listOf("XXX Sport", "beIN Sports"),
            filterHomeSection(channels, "SPORT", true).map { it.name }
        )
    }

    @Test
    fun detectsMoviesFromXtreamStyleUrlsAndTurkishLabels() {
        assertTrue(isFilm(M3uChannel("Film 2026", "https://iptv.example/movie/user/pass/77.mp4", "", "")))
        assertTrue(isFilm(M3uChannel("Film 2026", "https://iptv.example/vod/77.mkv", "", "")))
        assertFalse(isFilm(M3uChannel("Bir Dizi", "https://example.com/live/77.ts", "Diziler", "")))
        assertFalse(isFilm(M3uChannel("News", "https://example.com/live/77.ts", "Actualités", "")))
    }

}
