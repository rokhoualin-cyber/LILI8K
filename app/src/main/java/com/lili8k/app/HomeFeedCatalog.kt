package com.lili8k.app

/**
 * Builds the home feed from metadata actually supplied by the user's playlists.
 * Each VOD item is assigned to at most one curated row; no row invents recency,
 * popularity, or genre when the source does not provide a matching label.
 */
internal data class HomeFeedSectionData(
    val title: String,
    val channels: List<M3uChannel>,
    val circular: Boolean = false,
    val openSection: String = "FILMS"
)

private fun M3uChannel.homeMetadata(): String =
    (group + " " + name).lowercase()
        .replace('_', ' ')
        .replace('-', ' ')
        .replace(Regex("\\s+"), " ")

private fun M3uChannel.hasHomeLabel(vararg labels: String): Boolean {
    val metadata = homeMetadata()
    return labels.any { metadata.contains(it) }
}

internal fun buildHomeFeedSections(
    live: List<M3uChannel>,
    films: List<M3uChannel>,
    series: List<M3uChannel>
): List<HomeFeedSectionData> {
    val claimed = mutableSetOf<String>()
    fun allocate(
        title: String,
        source: List<M3uChannel>,
        openSection: String,
        circular: Boolean = false,
        predicate: (M3uChannel) -> Boolean
    ): HomeFeedSectionData {
        val matches = source.filter { channel ->
            val key = channel.streamUrl
            key !in claimed && predicate(channel)
        }
        matches.forEach { claimed += it.streamUrl }
        return HomeFeedSectionData(title, matches, circular, openSection)
    }

    val rows = mutableListOf<HomeFeedSectionData>()
    rows += allocate("FOOTBALL LIVE", live, "SPORT LIVE", circular = true, predicate = ::isSportContent)
    rows += allocate("WESTERN", films, "FILMS") { it.hasHomeLabel("western", "western movie", "cowboy") }
    rows += allocate("ANIMAL", films, "FILMS") { it.hasHomeLabel("animal", "wildlife", "nature documentary") }
    rows += allocate("HOLLYWOOD", films, "FILMS") { it.hasHomeLabel("hollywood") }
    rows += allocate("TRENDING NOW", films, "FILMS") {
        it.hasHomeLabel("trending", "popular", "most watched", "top viewed")
    }
    rows += allocate("NOUVELLE SÉRIE", series, "SERIES") {
        it.hasHomeLabel("new series", "new season", "latest series", "recent series", "nouvelle série", "nouvelle saison")
    }
    rows += allocate("BUBBLE CARTOON", series + films, "KIDS") {
        isKidsContent(it) && it.hasHomeLabel("cartoon", "animation", "dessin animé", "كرتون")
    }
    rows += allocate("NOUVEAU FILM", films, "FILMS") {
        it.hasHomeLabel("new movie", "new release", "latest movie", "recent movie", "nouveau film", "nouveauté")
    }
    rows += allocate("ANIME", series + films, "SERIES") { it.hasHomeLabel("anime", "animé", "انمي", "أنمي") }
    rows += allocate("DRAMA", series + films, "SERIES") { it.hasHomeLabel("drama", "dramatic", "drame", "دراما") }
    rows += allocate("GLOBAL HIT", films, "FILMS") { it.hasHomeLabel("global hit", "world hit", "international hit") }
    rows += allocate("AFRICA EN SÉANCE", films, "FILMS") {
        it.hasHomeLabel("africa", "african", "alger", "algeria", "morocco", "tunisia", "afrique", "الجزائر", "المغرب", "تونس")
    }
    rows += allocate("ACTION MOVIE", films, "FILMS") { it.hasHomeLabel("action", "action movie", "film d'action") }
    rows += allocate("KIDS", series + films, "KIDS", predicate = ::isKidsContent)

    val remainingFilms = films.filter { it.streamUrl !in claimed }
    val selection = HomeFeedSectionData("SÉLECTION DE FILMS", remainingFilms, openSection = "FILMS")
    val byTitle = rows.associateBy { it.title }
    val featuredOrder = listOf("NOUVEAU FILM", "NOUVELLE SÉRIE", "TRENDING NOW")
    val featuredRows = featuredOrder.mapNotNull(byTitle::get)
    val otherRows = rows.filterNot { it.title in featuredOrder || it.title == "FOOTBALL LIVE" }
    val liveRow = rows.first { it.title == "FOOTBALL LIVE" }
    return listOf(liveRow) + featuredRows + listOf(selection) + otherRows
}
