package com.zizocinema.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdultContentFilterTest {
    @Test
    fun detectsAdultLabelsInFrenchAndArabic() {
        assertTrue(isAdultContent(M3uChannel("Chaîne adulte", "https://example.com/a", "Divers", "")))
        assertTrue(isAdultContent(M3uChannel("Cinema", "https://example.com/b", "Réservé aux adultes", "")))
        assertTrue(isAdultContent(M3uChannel("قناة", "https://example.com/c", "للكبار فقط", "")))
        assertTrue(isAdultContent(M3uChannel("محتوى", "https://example.com/d", "إباحي", "")))
    }

    @Test
    fun keepsOrdinaryChannelsVisible() {
        assertFalse(isAdultContent(M3uChannel("France Info", "https://example.com/news", "Actualités", "")))
        assertFalse(isAdultContent(M3uChannel("Sports 1", "https://example.com/sport", "Football", "")))
    }

    @Test
    fun parentalSettingFiltersAdultEntriesFromAnyCatalogIncludingEpisodes() {
        val entries = listOf(
            M3uChannel("Épisode 1", "https://example.com/episode", "Série", ""),
            M3uChannel("Chaîne adulte", "https://example.com/adult", "Adultes", "")
        )
        assertTrue(filterAdultContent(entries, true).map { it.name } == listOf("Épisode 1"))
        assertTrue(filterAdultContent(entries, false) == entries)
    }
}
