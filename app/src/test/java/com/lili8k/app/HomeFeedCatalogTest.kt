package com.lili8k.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFeedCatalogTest {
    @Test
    fun assignsEachVodItemToAtMostOneCuratedRow() {
        val western = M3uChannel("The Western", "https://example.com/western", "Western", "")
        val action = M3uChannel("Action Feature", "https://example.com/action", "Action", "")
        val anime = M3uChannel("Anime Series", "https://example.com/anime", "Anime", "")
        val liveSport = M3uChannel("beIN Sports", "https://example.com/live", "Football", "")
        val rows = buildHomeFeedSections(
            live = listOf(liveSport),
            films = listOf(western, action),
            series = listOf(anime)
        )
        val vodRows = rows.filterNot { it.title == "FOOTBALL LIVE" }
        val assigned = vodRows.flatMap { it.channels }.map { it.streamUrl }
        assertEquals(assigned.size, assigned.distinct().size)
        assertTrue(rows.first { it.title == "WESTERN" }.channels.contains(western))
        assertTrue(rows.first { it.title == "ACTION MOVIE" }.channels.contains(action))
        assertTrue(rows.first { it.title == "ANIME" }.channels.contains(anime))
        assertEquals(listOf(liveSport), rows.first { it.title == "FOOTBALL LIVE" }.channels)
    }

    @Test
    fun doesNotPretendUnlabelledItemsAreNewOrTrending() {
        val film = M3uChannel("The Matrix", "https://example.com/matrix", "Sci-Fi", "")
        val series = M3uChannel("A Series", "https://example.com/series", "Drama", "")
        val rows = buildHomeFeedSections(emptyList(), listOf(film), listOf(series))
        assertTrue(rows.first { it.title == "TRENDING NOW" }.channels.isEmpty())
        assertTrue(rows.first { it.title == "NOUVEAU FILM" }.channels.isEmpty())
        assertTrue(rows.first { it.title == "NOUVELLE SÉRIE" }.channels.isEmpty())
        assertEquals(listOf(film), rows.first { it.title == "SÉLECTION DE FILMS" }.channels)
    }

    @Test
    fun placesMovieBoxStyleFeaturedRowsBeforeGenreRows() {
        val rows = buildHomeFeedSections(emptyList(), emptyList(), emptyList())
        val titles = rows.map { it.title }
        assertTrue(titles.indexOf("NOUVEAU FILM") < titles.indexOf("NOUVELLE SÉRIE"))
        assertTrue(titles.indexOf("NOUVELLE SÉRIE") < titles.indexOf("TRENDING NOW"))
        assertTrue(titles.indexOf("TRENDING NOW") < titles.indexOf("SÉLECTION DE FILMS"))
    }

    @Test
    fun keepsRowsVisibleWhenSourceHasNoMatchingMetadata() {
        val rows = buildHomeFeedSections(emptyList(), emptyList(), emptyList())
        assertTrue(rows.any { it.title == "TRENDING NOW" && it.channels.isEmpty() })
        assertTrue(rows.any { it.title == "AFRICA EN SÉANCE" && it.channels.isEmpty() })
    }
}
