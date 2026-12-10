package com.lili8k.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private val WorldBackground = Color(0xFF090914)
private val WorldAccent = Color(0xFF45E0A2)
private val WorldText = Color(0xFFF4F1FF)

private data class WorldResult(
    val id: String,
    val title: String,
    val details: String,
    val summary: String,
    val imageUrl: String?,
    val webUrl: String
)

private data class OfficialFreeChannel(
    val name: String,
    val description: String,
    val url: String
)

private val officialFreeChannels = listOf(
    OfficialFreeChannel(
        "EPTV — Télévision publique algérienne",
        "Portail WebTV officiel de l'Établissement public de télévision.",
        "https://www.entv.dz/ar/webtv"
    ),
    OfficialFreeChannel(
        "TV1 — الأولى",
        "Page officielle de la chaîne الأولى sur le site EPTV.",
        "https://www.entv.dz/ar/tv1"
    ),
    OfficialFreeChannel(
        "EPTV — YouTube officiel",
        "Chaîne YouTube vérifiée de l'Établissement public de télévision.",
        "https://www.youtube.com/@ChaineEPTV/live"
    )
)

private fun openWorldUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private fun searchTvMazeShows(query: String): List<WorldResult> {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val connection = URL("https://api.tvmaze.com/search/shows?q=$encoded").openConnection() as HttpURLConnection
    connection.requestMethod = "GET"
    connection.connectTimeout = 12000
    connection.readTimeout = 12000
    connection.setRequestProperty("Accept", "application/json")
    connection.setRequestProperty("User-Agent", "LILI8K-Android/0.3")
    try {
        if (connection.responseCode !in 200..299) {
            throw IllegalStateException("Service séries indisponible : " + connection.responseCode)
        }
        val array = org.json.JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
        return (0 until array.length()).mapNotNull { index ->
            val show = array.optJSONObject(index)?.optJSONObject("show") ?: return@mapNotNull null
            val image = show.optJSONObject("image")
            val genresArray = show.optJSONArray("genres")
            val genres = if (genresArray == null) "" else (0 until genresArray.length())
                .map { genresArray.optString(it) }.joinToString(" · ")
            val rawSummary = show.optString("summary", "")
            WorldResult(
                id = "tvmaze-" + show.optInt("id"),
                title = show.optString("name", "Sans titre"),
                details = listOf(show.optString("premiered", "").take(4), show.optString("status", ""), genres)
                    .filter { it.isNotBlank() }.joinToString(" · "),
                summary = rawSummary.replace(Regex("<[^>]*>"), " ")
                    .replace("&amp;", "&").replace("&nbsp;", " ").trim(),
                imageUrl = image?.optString("medium")?.takeIf { it.isNotBlank() && it != "null" },
                webUrl = show.optString("url", "https://www.tvmaze.com")
            )
        }
    } finally {
        connection.disconnect()
    }
}

private fun searchWikidataFilms(query: String): List<WorldResult> {
    val safeQuery = query.replace("\\", "\\\\").replace("\"", "\\\"")
    val sparql = """
        SELECT ?item ?itemLabel ?itemDescription ?date ?image WHERE {
          ?item wdt:P31/wdt:P279* wd:Q11424;
                rdfs:label ?label.
          FILTER(LANG(?label) = "fr" || LANG(?label) = "en" || LANG(?label) = "ar")
          FILTER(CONTAINS(LCASE(STR(?label)), LCASE("$safeQuery")))
          OPTIONAL { ?item wdt:P577 ?date. }
          OPTIONAL { ?item wdt:P18 ?image. }
          SERVICE wikibase:label { bd:serviceParam wikibase:language "fr,en,ar". }
        }
        LIMIT 25
    """.trimIndent()
    val encoded = URLEncoder.encode(sparql, "UTF-8")
    val connection = URL("https://query.wikidata.org/sparql?query=$encoded&format=json")
        .openConnection() as HttpURLConnection
    connection.requestMethod = "GET"
    connection.connectTimeout = 15000
    connection.readTimeout = 20000
    connection.setRequestProperty("Accept", "application/sparql-results+json")
    connection.setRequestProperty("User-Agent", "LILI8K-Android/0.3 (film discovery)")
    try {
        if (connection.responseCode !in 200..299) {
            throw IllegalStateException("Catalogue films indisponible : " + connection.responseCode)
        }
        val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val bindings = root.optJSONObject("results")?.optJSONArray("bindings") ?: return emptyList()
        val seen = mutableSetOf<String>()
        return (0 until bindings.length()).mapNotNull { index ->
            val item = bindings.optJSONObject(index) ?: return@mapNotNull null
            fun value(key: String): String = item.optJSONObject(key)?.optString("value", "").orEmpty()
            val uri = value("item")
            if (uri.isBlank() || !seen.add(uri)) return@mapNotNull null
            val date = value("date").take(4)
            val image = value("image").takeIf { it.isNotBlank() }
                ?.replace("http://", "https://")
            WorldResult(
                id = uri.substringAfterLast('/'),
                title = value("itemLabel").ifBlank { "Film sans titre" },
                details = date,
                summary = value("itemDescription"),
                imageUrl = image,
                webUrl = uri
            )
        }
    } finally {
        connection.disconnect()
    }
}

@Composable
fun WorldDiscoveryScreen(onBack: () -> Unit) {
    var activeCategory by remember { mutableStateOf("FILMS") }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<WorldResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf(false) }
    var resultFilter by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf("RELEVANCE") }
    var searchRequestId by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val categories = listOf("FILMS", "SÉRIES", "CHAÎNES GRATUITES")

    Box(
        modifier = Modifier.fillMaxSize().background(WorldBackground)
            .padding(horizontal = 28.dp, vertical = 22.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹  RETOUR", color = WorldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onBack() }.padding(vertical = 8.dp))
                Spacer(Modifier.width(22.dp))
                Text("LILI8K WORLD", color = WorldText, fontSize = 21.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("DÉCOUVREZ VOTRE UNIVERS", color = WorldText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(
                    when (activeCategory) {
                        "FILMS" -> "Recherche de films via Wikidata."
                        "SÉRIES" -> "Recherche de séries via TVmaze."
                        else -> "Accès aux chaînes et portails officiels gratuits."
                    },
                    color = WorldText.copy(alpha = .72f), fontSize = 13.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { category ->
                    val selected = activeCategory == category
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(20.dp))
                            .background(if (selected) WorldAccent.copy(alpha = .16f) else Color.White.copy(alpha = .05f))
                            .border(1.dp, if (selected) WorldAccent else Color.White.copy(alpha = .18f), RoundedCornerShape(20.dp))
                            .clickable {
                                searchRequestId++
                                loading = false
                                activeCategory = category
                                error = ""
                                results = emptyList()
                                resultFilter = ""
                                sortMode = "RELEVANCE"
                                searched = false
                                query = ""
                            }
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(category, color = if (selected) WorldAccent else WorldText.copy(alpha = .82f),
                            fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (activeCategory == "FILMS" || activeCategory == "SÉRIES") {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it }, modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text(if (activeCategory == "FILMS") "Nom du film" else "Nom de la série", color = WorldText.copy(alpha = .7f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = WorldText, unfocusedTextColor = WorldText,
                            focusedBorderColor = WorldAccent, unfocusedBorderColor = WorldText.copy(alpha = .35f),
                            cursorColor = WorldAccent
                        )
                    )
                    Button(
                        onClick = {
                            if (query.isBlank()) error = "Saisissez un titre pour lancer la recherche."
                            else {
                                loading = true
                                error = ""
                                searched = true
                                results = emptyList()
                                resultFilter = ""
                                sortMode = "RELEVANCE"
                                val requestedQuery = query.trim()
                                val filmSearch = activeCategory == "FILMS"
                                val requestId = searchRequestId + 1
                                searchRequestId = requestId
                                scope.launch {
                                    try {
                                        val fetchedResults = withContext(Dispatchers.IO) {
                                            if (filmSearch) searchWikidataFilms(requestedQuery)
                                            else searchTvMazeShows(requestedQuery)
                                        }
                                        if (searchRequestId == requestId) {
                                            results = fetchedResults
                                            if (fetchedResults.isEmpty()) error = "Aucun résultat trouvé."
                                        }
                                    } catch (exception: Exception) {
                                        if (searchRequestId == requestId) {
                                            error = exception.message ?: "Impossible de contacter le catalogue."
                                        }
                                    } finally {
                                        if (searchRequestId == requestId) loading = false
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WorldAccent, contentColor = WorldBackground)
                    ) { Text("RECHERCHER", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }

                if (loading) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = WorldAccent)
                    }
                } else if (error.isNotBlank()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text(error, color = WorldText.copy(alpha = .8f), fontSize = 13.sp)
                    }
                } else if (results.isNotEmpty()) {
                    val filteredResults = results.filter { item ->
                        val filter = resultFilter.trim()
                        filter.isBlank() ||
                            item.title.contains(filter, ignoreCase = true) ||
                            item.details.contains(filter, ignoreCase = true) ||
                            item.summary.contains(filter, ignoreCase = true)
                    }
                    val sortedResults = when (sortMode) {
                        "TITLE" -> filteredResults.sortedBy { it.title.lowercase() }
                        "YEAR" -> filteredResults.sortedByDescending { Regex("\\b(19|20)\\d{2}\\b").find(it.details)?.value?.toIntOrNull() ?: 0 }
                        else -> filteredResults
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = resultFilter,
                            onValueChange = { resultFilter = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Filtrer par titre, année ou genre", color = WorldText.copy(alpha = .7f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = WorldText, unfocusedTextColor = WorldText,
                                focusedBorderColor = WorldAccent, unfocusedBorderColor = WorldText.copy(alpha = .35f),
                                cursorColor = WorldAccent
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf("RELEVANCE" to "PERTINENCE", "TITLE" to "TITRE A-Z", "YEAR" to "ANNEE ↓").forEach { (mode, label) ->
                                val selected = sortMode == mode
                                Box(
                                    Modifier.clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) WorldAccent.copy(alpha = .16f) else Color.White.copy(alpha = .05f))
                                        .border(1.dp, if (selected) WorldAccent else Color.White.copy(alpha = .16f), RoundedCornerShape(16.dp))
                                        .clickable { sortMode = mode }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(label, color = if (selected) WorldAccent else WorldText.copy(alpha = .78f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${sortedResults.size} / ${results.size} résultat(s)",
                                color = WorldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold
                            )
                            if (resultFilter.isNotBlank()) {
                                Text(
                                    "EFFACER LE FILTRE",
                                    color = WorldAccent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { resultFilter = "" }.padding(6.dp)
                                )
                            }
                        }
                        if (sortedResults.isEmpty()) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Text("Aucun résultat ne correspond à ce filtre.", color = WorldText.copy(alpha = .75f), fontSize = 13.sp)
                            }
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(sortedResults, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = .055f))
                                    .clickable { openWorldUrl(context, item.webUrl) }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (item.imageUrl != null) {
                                    AsyncImage(model = item.imageUrl, contentDescription = item.title,
                                        modifier = Modifier.width(76.dp).height(108.dp).clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop)
                                } else {
                                    Box(Modifier.width(76.dp).height(108.dp).clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = .08f)), contentAlignment = Alignment.Center) {
                                        Text("LILI8K", color = WorldAccent, fontSize = 10.sp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(item.title, color = WorldText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    if (item.details.isNotBlank()) Text(item.details, color = WorldAccent, fontSize = 10.sp)
                                    if (item.summary.isNotBlank()) {
                                        val summary = item.summary.take(260) + if (item.summary.length > 260) "…" else ""
                                        Text(summary, color = WorldText.copy(alpha = .72f), fontSize = 11.sp, maxLines = 4)
                                    }
                                    Text(
                                        if (activeCategory == "FILMS") "Ouvrir la fiche Wikidata ↗" else "Ouvrir la fiche TVmaze ↗",
                                        color = WorldAccent, fontSize = 10.sp
                                    )
                                }
                            }
                        }
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text(if (searched) "Aucun contenu à afficher." else "Recherchez un titre pour afficher les fiches réelles.",
                            color = WorldText.copy(alpha = .7f), fontSize = 13.sp)
                    }
                }
                Text(
                    if (activeCategory == "FILMS")
                        "Métadonnées : Wikidata · Les fiches ne donnent aucun droit de diffusion."
                    else
                        "Métadonnées séries : TVmaze · CC BY-SA · Aucun flux vidéo n'est fourni.",
                    color = WorldText.copy(alpha = .45f), fontSize = 9.sp
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(officialFreeChannels, key = { it.name }) { channel ->
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = .055f))
                                .border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(14.dp))
                                .clickable { openWorldUrl(context, channel.url) }
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(channel.name, color = WorldText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(channel.description, color = WorldText.copy(alpha = .7f), fontSize = 11.sp)
                            Text("OUVRIR LA SOURCE OFFICIELLE ↗", color = WorldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(
                    "Liens officiels EPTV. La disponibilité du direct dépend du diffuseur et des droits de chaque programme.",
                    color = WorldText.copy(alpha = .45f), fontSize = 9.sp
                )
            }
        }
    }
}
