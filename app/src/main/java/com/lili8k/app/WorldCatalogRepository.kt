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


private const val NEXONIC_VERIFIED_M3U = "https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/verified.m3u"
private const val NEXONIC_FREE_MOVIES_M3U = "https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/vod/movies.m3u"
private const val NEXONIC_FREE_SERIES_M3U = "https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/vod/series.m3u"

private data class WorldM3uItem(val attributes: Map<String, String>, val title: String, val url: String)

private fun parseWorldM3u(raw: String): List<WorldM3uItem> {
    val result = ArrayList<WorldM3uItem>()
    var attributes: Map<String, String>? = null
    var title = ""
    val pattern = Regex("([A-Za-z0-9_-]+)=\\\"([^\\\"]*)\\\"")
    raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
        if (line.startsWith("#EXTINF:", true)) {
            val comma = line.lastIndexOf(',')
            val meta = if (comma >= 0) line.substring(0, comma) else line
            title = if (comma >= 0) line.substring(comma + 1).trim() else ""
            attributes = pattern.findAll(meta).associate { it.groupValues[1].lowercase(Locale.ROOT) to it.groupValues[2] }
        } else if (!line.startsWith("#") && line.startsWith("http", true) && attributes != null) {
            val attrs = attributes ?: emptyMap()
            result.add(WorldM3uItem(attrs, title.ifBlank { attrs["tvg-name"].orEmpty() }, line))
            attributes = null
            title = ""
        }
    }
    return result
}

internal fun loadWorldChannelsByLanguage(language: String = "", countryCode: String = ""): List<WorldEntry> {
    val playlist = parseWorldM3u(worldGet(NEXONIC_VERIFIED_M3U, "audio/x-mpegurl,*/*"))
    val lang = language.trim().lowercase(Locale.ROOT)
    val country = countryCode.trim().uppercase(Locale.ROOT)
    return playlist.mapNotNull { item ->
        val a = item.attributes
        val itemLanguage = a["tvg-language"].orEmpty()
        val itemCountry = a["tvg-country"].orEmpty()
        if (lang.isNotBlank() && !itemLanguage.split(',', ';').any { it.trim().equals(lang, true) }) return@mapNotNull null
        if (country.isNotBlank() && !itemCountry.equals(country, true)) return@mapNotNull null
        val name = item.title.ifBlank { a["tvg-name"].orEmpty() }
        if (name.isBlank()) return@mapNotNull null
        WorldEntry(
            id = "free-tv-" + (a["tvg-id"] ?: item.url),
            title = name,
            details = listOf(itemCountry, itemLanguage, a["group-title"].orEmpty(), "Vérifiée récemment").filter { it.isNotBlank() }.joinToString(" · "),
            summary = "Chaîne publique gratuite, sans abonnement. Disponibilité selon le diffuseur et le pays.",
            imageUrl = a["tvg-logo"]?.takeIf { it.startsWith("http") },
            actionUrl = item.url,
            kind = "CHANNEL",
            country = itemCountry
        )
    }.distinctBy { it.actionUrl }.sortedBy { it.title.lowercase(Locale.ROOT) }.take(500)
}

internal fun loadWorldFreeVod(type: String): List<WorldEntry> {
    require(type == "movie" || type == "series") { "Type de contenu non pris en charge." }
    val url = if (type == "movie") NEXONIC_FREE_MOVIES_M3U else NEXONIC_FREE_SERIES_M3U
    val playlistEntries = runCatching {
        parseWorldM3u(worldGet(url, "audio/x-mpegurl,*/*")).mapNotNull { item ->
            val a = item.attributes
            val licence = a["x-licence"].orEmpty()
            val normalized = licence.lowercase(Locale.ROOT)
            val allowed = normalized.contains("public domain") || normalized.contains("cc0") ||
                normalized.contains("cc by 4.0") || normalized.contains("cc by 3.0") ||
                normalized.contains("cc by-sa 4.0") || normalized.contains("cc by-sa 3.0")
            if (!allowed) return@mapNotNull null
            val name = item.title.ifBlank { a["tvg-name"].orEmpty() }
            if (name.isBlank()) return@mapNotNull null
            val source = a["x-source"].orEmpty()
            WorldEntry(
                id = "free-vod-" + item.url,
                title = name,
                details = listOf(a["x-year"].orEmpty(), a["group-title"].orEmpty(), licence)
                    .filter { it.isNotBlank() }.joinToString(" · "),
                summary = "محتوى برخصة مفتوحة أو ملكية عامة. المصدر الأصلي: " + source,
                imageUrl = a["tvg-logo"]?.takeIf { it.startsWith("http") },
                actionUrl = item.url,
                kind = if (type == "movie") "FREE_MOVIE" else "FREE_SERIES",
                country = source
            )
        }
    }.getOrDefault(emptyList())

    // Internet Archive search also finds standalone television recordings and does not
    // reliably identify season/episode relationships. Keep it in the movie catalogue only.
    // Explicitly categorized, openly licensed series from Nexonic remain available above.
    val archiveEntries = if (type == "movie") {
        runCatching { loadInternetArchiveVod(type) }.getOrDefault(emptyList())
    } else emptyList()
    return (playlistEntries + archiveEntries).distinctBy { it.actionUrl }
        .sortedBy { it.title.lowercase(Locale.ROOT) }.take(300)
}

private fun loadInternetArchiveVod(type: String): List<WorldEntry> {
    val query = if (type == "movie") "mediatype:movies" else
        "mediatype:movies AND (subject:television OR subject:tv OR subject:series)"
    val searchUrl = "https://archive.org/advancedsearch.php?q=" + worldEncode(query) +
        "&fl[]=identifier&fl[]=title&fl[]=year&fl[]=description&rows=35&page=1&output=json"
    val search = JSONObject(worldGet(searchUrl))
    val docs = search.optJSONObject("response")?.optJSONArray("docs") ?: JSONArray()
    val output = ArrayList<WorldEntry>()
    for (index in 0 until minOf(docs.length(), 20)) {
        val doc = docs.optJSONObject(index) ?: continue
        val identifier = doc.optString("identifier")
        if (identifier.isBlank()) continue
        val metadata = runCatching {
            JSONObject(worldGet("https://archive.org/metadata/" + worldEncode(identifier)))
        }.getOrNull() ?: continue
        val meta = metadata.optJSONObject("metadata") ?: continue
        val rights = listOf(
            meta.optString("rights"), meta.optString("licenseurl"), meta.optString("license")
        ).joinToString(" ").lowercase(Locale.ROOT)
        val openlyLicensed = rights.contains("public domain") ||
            rights.contains("creativecommons.org/licenses/by/") ||
            rights.contains("creativecommons.org/licenses/by-sa/") ||
            rights.contains("creativecommons.org/publicdomain/")
        if (!openlyLicensed) continue
        val files = metadata.optJSONArray("files") ?: continue
        val playable = (0 until files.length()).mapNotNull { fileIndex ->
            files.optJSONObject(fileIndex)
        }.firstOrNull { file ->
            val name = file.optString("name").lowercase(Locale.ROOT)
            val format = file.optString("format").lowercase(Locale.ROOT)
            (name.endsWith(".mp4") || name.endsWith(".m4v") || name.endsWith(".webm") ||
                name.endsWith(".ogv")) &&
                !name.contains("_thumb") && !name.contains("sample") &&
                file.optString("private") != "true" &&
                (format.contains("mpeg4") || format.contains("h.264") ||
                    format.contains("webm") || name.endsWith(".ogv") || name.endsWith(".mp4"))
        } ?: continue
        val filename = playable.optString("name")
        if (filename.isBlank()) continue
        val encodedFilename = filename.split("/").joinToString("/") { worldEncode(it) }
        val streamUrl = "https://archive.org/download/" + worldEncode(identifier) + "/" + encodedFilename
        val title = meta.optString("title").ifBlank { doc.optString("title") }.ifBlank { identifier }
        val year = meta.optString("year").ifBlank { doc.optString("year") }
        val description = meta.optString("description").ifBlank { doc.optString("description") }
            .replace(Regex("<[^>]*>"), " ").take(600)
        val poster = "https://archive.org/services/img/" + worldEncode(identifier)
        output.add(
            WorldEntry(
                id = "archive-" + identifier,
                title = title,
                details = listOf(year, "Internet Archive", rights).filter { it.isNotBlank() }
                    .joinToString(" · ").take(180),
                summary = (description + "\nLicence/source : " + rights).trim(),
                imageUrl = poster,
                actionUrl = streamUrl,
                kind = if (type == "movie") "FREE_MOVIE" else "FREE_SERIES",
                country = "https://archive.org/details/" + identifier
            )
        )
    }
    return output
}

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
