package com.lili8k.app

import android.util.Xml
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class WorldEntry(
    val id: String,
    val title: String,
    val details: String,
    val summary: String,
    val imageUrl: String?,
    val actionUrl: String,
    val kind: String,
    val country: String = "",
    val guideUrl: String? = null,
    val guideChannelId: String? = null,
    val referrer: String? = null,
    val userAgent: String? = null
)

private fun worldGet(url: String, accept: String = "application/json", apiKey: String = ""): String {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15000
        readTimeout = 30000
        setRequestProperty("Accept", accept)
        setRequestProperty("User-Agent", "LILI8K-Android/0.4.4")
        if (apiKey.isNotBlank()) setRequestProperty("X-API-Key", apiKey)
    }
    return try {
        val code = connection.responseCode
        if (code !in 200..299) throw IllegalStateException("Source HTTP " + code)
        connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

private fun worldEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

internal fun loadWorldChannels(countryCode: String = "", query: String = ""): List<WorldEntry> {
    val channelJson = JSONArray(worldGet("https://iptv-org.github.io/api/channels.json"))
    val streamJson = JSONArray(worldGet("https://iptv-org.github.io/api/streams.json"))
    val logoJson = JSONArray(worldGet("https://iptv-org.github.io/api/logos.json"))
    val guideJson = JSONArray(worldGet("https://iptv-org.github.io/api/guides.json"))
    val streams = HashMap<String, String>()
    val streamLabels = HashMap<String, String>()
    val streamReferrers = HashMap<String, String>()
    val streamAgents = HashMap<String, String>()
    for (index in 0 until streamJson.length()) {
        val stream = streamJson.optJSONObject(index) ?: continue
        val channelId = stream.optString("channel")
        val streamUrl = stream.optString("url")
        if (channelId.isBlank() || !streamUrl.startsWith("http")) continue
        val labels = stream.optJSONArray("labels")
        val labelText = if (labels == null) "" else
            (0 until labels.length()).joinToString(", ") { labels.optString(it) }
        if (!streams.containsKey(channelId) || (streamLabels[channelId].orEmpty().contains("Geo-blocked") &&
                !labelText.contains("Geo-blocked"))) {
            streams[channelId] = streamUrl
            streamLabels[channelId] = labelText
            streamReferrers[channelId] = stream.optString("referrer")
            streamAgents[channelId] = stream.optString("user_agent")
        }
    }
    val logos = HashMap<String, String>()
    for (index in 0 until logoJson.length()) {
        val logo = logoJson.optJSONObject(index) ?: continue
        val id = logo.optString("channel")
        val url = logo.optString("url")
        if (id.isNotBlank() && url.startsWith("http") && !logos.containsKey(id)) logos[id] = url
    }
    val guides = HashMap<String, String>()
    for (index in 0 until guideJson.length()) {
        val guide = guideJson.optJSONObject(index) ?: continue
        val id = guide.optString("channel")
        val sources = guide.optJSONArray("sources") ?: continue
        val guideUrl = (0 until sources.length()).asSequence()
            .mapNotNull { sources.optJSONObject(it)?.optString("url") }
            .firstOrNull { it.startsWith("http") }
        if (id.isNotBlank() && guideUrl != null && !guides.containsKey(id)) guides[id] = guideUrl
    }

    val country = countryCode.trim().uppercase(Locale.ROOT)
    val term = query.trim()
    val output = ArrayList<WorldEntry>()
    for (index in 0 until channelJson.length()) {
        val channel = channelJson.optJSONObject(index) ?: continue
        val id = channel.optString("id")
        val name = channel.optString("name")
        val countryId = channel.optString("country")
        if (id.isBlank() || name.isBlank()) continue
        if (country.isNotBlank() && !country.equals(countryId, true)) continue
        if (term.isNotBlank() && !name.contains(term, true) &&
            !channel.optString("network").contains(term, true) &&
            !channel.optString("categories").contains(term, true)) continue
        val streamUrl = streams[id] ?: continue
        val categories = channel.optJSONArray("categories")
        val categoryText = if (categories == null) "" else
            (0 until categories.length()).joinToString(" · ") { categories.optString(it) }
        val labels = streamLabels[id].orEmpty()
        output.add(
            WorldEntry(
                id = "iptv-" + id,
                title = name,
                details = listOf(countryId, categoryText, labels).filter { it.isNotBlank() }.joinToString(" · "),
                summary = "Flux listé par IPTV-org. " +
                    if (labels.isBlank()) "Vérifiez la disponibilité du diffuseur." else "Avertissement du flux : " + labels,
                imageUrl = logos[id],
                actionUrl = streamUrl,
                kind = "CHANNEL",
                country = countryId,
                guideUrl = guides[id],
                guideChannelId = id,
                referrer = streamReferrers[id]?.takeIf { it.isNotBlank() },
                userAgent = streamAgents[id]?.takeIf { it.isNotBlank() }
            )
        )
        if (output.size >= 350) break
    }
    return output.sortedBy { it.title.lowercase(Locale.ROOT) }
}

internal fun loadWorldEpg(channelId: String, guideUrl: String): List<WorldEntry> {
    val xml = worldGet(guideUrl, "application/xml,text/xml,*/*")
    val parser = Xml.newPullParser()
    parser.setInput(StringReader(xml))
    val results = ArrayList<WorldEntry>()
    var event = parser.eventType
    var inProgramme = false
    var currentChannel = ""
    var start = ""
    var stop = ""
    var title = ""
    var description = ""
    while (event != XmlPullParser.END_DOCUMENT) {
        when (event) {
            XmlPullParser.START_TAG -> when (parser.name) {
                "programme" -> {
                    inProgramme = true
                    currentChannel = parser.getAttributeValue(null, "channel").orEmpty()
                    start = parser.getAttributeValue(null, "start").orEmpty()
                    stop = parser.getAttributeValue(null, "stop").orEmpty()
                    title = ""
                    description = ""
                }
                "title" -> if (inProgramme && title.isBlank()) title = parser.nextText()
                "desc" -> if (inProgramme && description.isBlank()) description = parser.nextText()
            }
            XmlPullParser.END_TAG -> if (parser.name == "programme" && inProgramme) {
                if (currentChannel == channelId && title.isNotBlank()) {
                    results.add(
                        WorldEntry(
                            id = "epg-" + channelId + "-" + start,
                            title = title,
                            details = "Début : " + start.take(12) + " · Fin : " + stop.take(12),
                            summary = description,
                            imageUrl = null,
                            actionUrl = guideUrl,
                            kind = "EPG"
                        )
                    )
                    if (results.size >= 80) break
                }
                inProgramme = false
            }
        }
        event = parser.next()
    }
    return results
}

internal fun searchWorldShows(query: String): List<WorldEntry> {
    val array = JSONArray(worldGet("https://api.tvmaze.com/search/shows?q=" + worldEncode(query)))
    val results = ArrayList<WorldEntry>()
    for (index in 0 until array.length()) {
        val show = array.optJSONObject(index)?.optJSONObject("show") ?: continue
        val genres = show.optJSONArray("genres")
        val genreText = if (genres == null) "" else
            (0 until genres.length()).joinToString(" · ") { genres.optString(it) }
        val image = show.optJSONObject("image")
        val summary = show.optString("summary").replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&").replace("&nbsp;", " ").trim()
        results.add(
            WorldEntry(
                id = "tvmaze-" + show.optInt("id"),
                title = show.optString("name", "Sans titre"),
                details = listOf(show.optString("premiered").take(4), show.optString("status"), genreText)
                    .filter { it.isNotBlank() }.joinToString(" · "),
                summary = summary,
                imageUrl = image?.optString("medium")?.takeIf { it.startsWith("http") },
                actionUrl = show.optString("url", "https://www.tvmaze.com"),
                kind = "SERIES"
            )
        )
    }
    return results
}

internal fun loadWorldEpisodes(countryCode: String = ""): List<WorldEntry> {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val country = countryCode.trim().uppercase(Locale.ROOT)
    val url = if (country.isNotBlank()) {
        "https://api.tvmaze.com/schedule?country=" + worldEncode(country) + "&date=" + date
    } else {
        "https://api.tvmaze.com/schedule/web?date=" + date
    }
    val array = JSONArray(worldGet(url))
    val results = ArrayList<WorldEntry>()
    for (index in 0 until array.length()) {
        val episode = array.optJSONObject(index) ?: continue
        val show = episode.optJSONObject("show") ?: continue
        val image = show.optJSONObject("image")
        val episodeName = episode.optString("name", "Épisode")
        val season = episode.optInt("season")
        val number = episode.optInt("number")
        val summary = episode.optString("summary").replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&").replace("&nbsp;", " ").trim()
        results.add(
            WorldEntry(
                id = "episode-" + episode.optInt("id"),
                title = show.optString("name") + " — " + episodeName,
                details = "S" + season + " · E" + number + " · " + episode.optString("airdate") + " " + episode.optString("airtime"),
                summary = summary,
                imageUrl = image?.optString("medium")?.takeIf { it.startsWith("http") },
                actionUrl = show.optString("url", "https://www.tvmaze.com"),
                kind = "EPISODE"
            )
        )
    }
    return results
}

internal fun searchWorldMovies(query: String, tmdbApiKey: String = ""): List<WorldEntry> {
    if (tmdbApiKey.isNotBlank()) {
        val root = JSONObject(worldGet(
            "https://api.themoviedb.org/3/search/movie?include_adult=false&language=fr-FR&page=1&query=" +
                worldEncode(query) + "&api_key=" + worldEncode(tmdbApiKey)
        ))
        val array = root.optJSONArray("results") ?: JSONArray()
        val results = ArrayList<WorldEntry>()
        for (index in 0 until array.length()) {
            val movie = array.optJSONObject(index) ?: continue
            val poster = movie.optString("poster_path")
            results.add(
                WorldEntry(
                    id = "tmdb-" + movie.optInt("id"),
                    title = movie.optString("title", "Film sans titre"),
                    details = movie.optString("release_date").take(4) + " · TMDB",
                    summary = movie.optString("overview"),
                    imageUrl = if (poster.isNotBlank() && poster != "null") "https://image.tmdb.org/t/p/w500" + poster else null,
                    actionUrl = "https://www.themoviedb.org/movie/" + movie.optInt("id"),
                    kind = "FILM"
                )
            )
        }
        return results
    }
    val safeQuery = query.replace("\\", "\\\\").replace("\"", "\\\"")
    val sparql = """
        SELECT ?item ?itemLabel ?itemDescription ?date ?image WHERE {
          ?item wdt:P31/wdt:P279* wd:Q11424; rdfs:label ?label.
          FILTER(LANG(?label) = "fr" || LANG(?label) = "en" || LANG(?label) = "ar")
          FILTER(CONTAINS(LCASE(STR(?label)), LCASE("$safeQuery")))
          OPTIONAL { ?item wdt:P577 ?date. }
          OPTIONAL { ?item wdt:P18 ?image. }
          SERVICE wikibase:label { bd:serviceParam wikibase:language "fr,en,ar". }
        } LIMIT 30
    """.trimIndent()
    val root = JSONObject(worldGet(
        "https://query.wikidata.org/sparql?query=" + worldEncode(sparql) + "&format=json",
        "application/sparql-results+json"
    ))
    val bindings = root.optJSONObject("results")?.optJSONArray("bindings") ?: JSONArray()
    val seen = HashSet<String>()
    val results = ArrayList<WorldEntry>()
    for (index in 0 until bindings.length()) {
        val item = bindings.optJSONObject(index) ?: continue
        fun value(key: String) = item.optJSONObject(key)?.optString("value").orEmpty()
        val uri = value("item")
        if (uri.isBlank() || !seen.add(uri)) continue
        results.add(
            WorldEntry(
                id = uri.substringAfterLast('/'),
                title = value("itemLabel").ifBlank { "Film sans titre" },
                details = value("date").take(4) + " · Wikidata",
                summary = value("itemDescription"),
                imageUrl = value("image").takeIf { it.startsWith("http") }?.replace("http://", "https://"),
                actionUrl = uri,
                kind = "FILM"
            )
        )
    }
    return results
}

internal fun loadTmdbTrending(apiKey: String): List<WorldEntry> {
    require(apiKey.isNotBlank()) { "Ajoutez une clé API TMDB dans SOURCES." }
    val root = JSONObject(worldGet(
        "https://api.themoviedb.org/3/trending/movie/week?language=fr-FR&api_key=" + worldEncode(apiKey)
    ))
    val array = root.optJSONArray("results") ?: JSONArray()
    val results = ArrayList<WorldEntry>()
    for (index in 0 until array.length()) {
        val movie = array.optJSONObject(index) ?: continue
        val poster = movie.optString("poster_path")
        results.add(
            WorldEntry(
                id = "tmdb-" + movie.optInt("id"),
                title = movie.optString("title", "Film sans titre"),
                details = movie.optString("release_date").take(4) + " · Tendance mondiale",
                summary = movie.optString("overview"),
                imageUrl = if (poster.isNotBlank() && poster != "null") "https://image.tmdb.org/t/p/w500" + poster else null,
                actionUrl = "https://www.themoviedb.org/movie/" + movie.optInt("id"),
                kind = "FILM"
            )
        )
    }
    return results
}

internal fun searchWorldAvailability(query: String, apiKey: String, region: String): List<WorldEntry> {
    require(apiKey.isNotBlank()) { "Ajoutez une clé API Watchmode dans SOURCES." }
    val encoded = worldEncode(query)
    val search = JSONObject(worldGet(
        "https://api.watchmode.com/v1/search/?search_field=name&search_value=" + encoded +
            "&types=movie,tv_series", apiKey = apiKey
    ))
    val candidates = ArrayList<JSONObject>()
    val movies = search.optJSONArray("title_results") ?: JSONArray()
    val shows = search.optJSONArray("tv_results") ?: JSONArray()
    for (index in 0 until movies.length()) movies.optJSONObject(index)?.let { candidates.add(it) }
    for (index in 0 until shows.length()) shows.optJSONObject(index)?.let { candidates.add(it) }
    val results = ArrayList<WorldEntry>()
    for (candidate in candidates.take(8)) {
        val id = candidate.optInt("id")
        if (id <= 0) continue
        val title = candidate.optString("name").ifBlank { candidate.optString("title") }
        val sources = runCatching {
            JSONArray(worldGet(
                "https://api.watchmode.com/v1/title/" + id + "/sources/?regions=" +
                    worldEncode(region.ifBlank { "DZ" }), apiKey = apiKey
            ))
        }.getOrNull() ?: JSONArray()
        val labels = ArrayList<String>()
        var firstUrl = ""
        for (sourceIndex in 0 until sources.length()) {
            val source = sources.optJSONObject(sourceIndex) ?: continue
            val name = source.optString("name")
            val type = source.optString("type")
            val price = source.optString("price")
            val format = source.optString("format")
            val line = listOf(name, type, format, price).filter { it.isNotBlank() }.joinToString(" · ")
            if (line.isNotBlank()) labels.add(line)
            if (firstUrl.isBlank()) firstUrl = source.optString("web_url")
        }
        results.add(
            WorldEntry(
                id = "watchmode-" + id,
                title = title.ifBlank { "Titre " + id },
                details = candidate.optString("year") + " · " + candidate.optString("type"),
                summary = if (labels.isEmpty()) "Aucune disponibilité retournée pour la région choisie." else labels.joinToString("\n"),
                imageUrl = candidate.optString("image_url").takeIf { it.startsWith("http") },
                actionUrl = firstUrl.ifBlank { "https://www.google.com/search?q=" + worldEncode(title) },
                kind = "AVAILABILITY"
            )
        )
    }
    return results
}
