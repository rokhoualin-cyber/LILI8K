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
import androidx.compose.foundation.layout.weight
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
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private val WorldBackground = Color(0xFF090914)
private val WorldAccent = Color(0xFF45E0A2)
private val WorldText = Color(0xFFF4F1FF)

private data class WorldShow(
    val id: Int,
    val name: String,
    val premiered: String,
    val status: String,
    val genres: String,
    val summary: String,
    val imageUrl: String?,
    val webUrl: String
)

private fun searchTvMazeShows(query: String): List<WorldShow> {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val connection = URL("https://api.tvmaze.com/search/shows?q=$encoded").openConnection() as HttpURLConnection
    connection.requestMethod = "GET"
    connection.connectTimeout = 12000
    connection.readTimeout = 12000
    connection.setRequestProperty("Accept", "application/json")
    connection.setRequestProperty("User-Agent", "LILI8K-Android/0.3")
    try {
        if (connection.responseCode !in 200..299) {
            throw IllegalStateException("Service indisponible : " + connection.responseCode)
        }
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val array = JSONArray(body)
        return (0 until array.length()).mapNotNull { index ->
            val show = array.optJSONObject(index)?.optJSONObject("show") ?: return@mapNotNull null
            val image = show.optJSONObject("image")
            val genresArray = show.optJSONArray("genres")
            val genres = if (genresArray == null) "" else (0 until genresArray.length())
                .map { genresArray.optString(it) }.joinToString(" · ")
            val rawSummary = show.optString("summary", "")
            WorldShow(
                id = show.optInt("id"),
                name = show.optString("name", "Sans titre"),
                premiered = show.optString("premiered", "").take(4),
                status = show.optString("status", ""),
                genres = genres,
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

@Composable
fun WorldDiscoveryScreen(onBack: () -> Unit) {
    var activeCategory by remember { mutableStateOf("SÉRIES") }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<WorldShow>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf(false) }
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
                Text("Catalogue de séries en direct depuis TVmaze.", color = WorldText.copy(alpha = .72f), fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { category ->
                    val selected = activeCategory == category
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(20.dp))
                            .background(if (selected) WorldAccent.copy(alpha = .16f) else Color.White.copy(alpha = .05f))
                            .border(1.dp, if (selected) WorldAccent else Color.White.copy(alpha = .18f), RoundedCornerShape(20.dp))
                            .clickable { activeCategory = category; error = ""; results = emptyList(); searched = false }
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(category, color = if (selected) WorldAccent else WorldText.copy(alpha = .82f),
                            fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (activeCategory == "SÉRIES") {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it }, modifier = Modifier.weight(1f),
                        singleLine = true, label = { Text("Nom de la série", color = WorldText.copy(alpha = .7f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = WorldText, unfocusedTextColor = WorldText,
                            focusedBorderColor = WorldAccent, unfocusedBorderColor = WorldText.copy(alpha = .35f),
                            cursorColor = WorldAccent
                        )
                    )
                    Button(
                        onClick = {
                            if (query.isBlank()) error = "Saisissez le nom d'une série."
                            else {
                                loading = true; error = ""; searched = true
                                scope.launch {
                                    try {
                                        results = withContext(Dispatchers.IO) { searchTvMazeShows(query.trim()) }
                                        if (results.isEmpty()) error = "Aucun résultat trouvé."
                                    } catch (exception: Exception) {
                                        error = exception.message ?: "Impossible de contacter le catalogue."
                                        results = emptyList()
                                    } finally { loading = false }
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
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(results, key = { it.id }) { show ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = .055f))
                                    .clickable {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(show.webUrl))) }
                                    }.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (show.imageUrl != null) {
                                    AsyncImage(model = show.imageUrl, contentDescription = show.name,
                                        modifier = Modifier.width(76.dp).height(108.dp).clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop)
                                } else {
                                    Box(Modifier.width(76.dp).height(108.dp).clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = .08f)), contentAlignment = Alignment.Center) {
                                        Text("LILI8K", color = WorldAccent, fontSize = 10.sp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(show.name, color = WorldText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text(listOf(show.premiered, show.status, show.genres).filter { it.isNotBlank() }.joinToString(" · "),
                                        color = WorldAccent, fontSize = 10.sp)
                                    if (show.summary.isNotBlank()) {
                                        val summary = show.summary.take(260) + if (show.summary.length > 260) "…" else ""
                                        Text(summary, color = WorldText.copy(alpha = .72f), fontSize = 11.sp, maxLines = 4)
                                    }
                                    Text("Ouvrir la fiche TVmaze ↗", color = WorldAccent, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text(if (searched) "Aucun contenu à afficher." else "Recherchez une série pour afficher les résultats réels.",
                            color = WorldText.copy(alpha = .7f), fontSize = 13.sp)
                    }
                }
                Text("Données séries : TVmaze · CC BY-SA · Les fiches n'incluent pas les droits de diffusion.",
                    color = WorldText.copy(alpha = .45f), fontSize = 9.sp)
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = .045f))
                        .border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(18.dp)).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (activeCategory == "FILMS")
                            "Le catalogue films sera activé avec une source de métadonnées autorisée."
                        else
                            "Les chaînes gratuites seront ajoutées uniquement après vérification de leurs sources et de leurs droits.",
                        color = WorldText.copy(alpha = .78f), fontSize = 13.sp
                    )
                }
            }
        }
    }
}
