package com.lili8k.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private val DocumentaryBg = Color(0xFF07101F)
private val DocumentaryAccent = Color(0xFF4B8DFF)
private val DocumentaryText = Color(0xFFF1F5FA)

private data class DocumentaryItem(
    val id: String,
    val title: String,
    val year: String,
    val description: String,
    val image: String?,
    val url: String
)

private fun searchDocumentaries(query: String): List<DocumentaryItem> {
    val safe = query.replace("\\", "\\\\").replace("\"", "\\\"")
    val sparql = """
        SELECT DISTINCT ?item ?itemLabel ?itemDescription ?date ?image WHERE {
          ?item wdt:P31/wdt:P279* wd:Q93204;
                rdfs:label ?label.
          FILTER(LANG(?label) = "fr" || LANG(?label) = "en" || LANG(?label) = "ar")
          FILTER(CONTAINS(LCASE(STR(?label)), LCASE("$safe")))
          OPTIONAL { ?item wdt:P577 ?date. }
          OPTIONAL { ?item wdt:P18 ?image. }
          SERVICE wikibase:label { bd:serviceParam wikibase:language "fr,en,ar". }
        }
        LIMIT 30
    """.trimIndent()
    val encoded = URLEncoder.encode(sparql, "UTF-8")
    val connection = URL("https://query.wikidata.org/sparql?query=$encoded&format=json")
        .openConnection() as HttpURLConnection
    connection.requestMethod = "GET"
    connection.connectTimeout = 15000
    connection.readTimeout = 20000
    connection.setRequestProperty("Accept", "application/sparql-results+json")
    connection.setRequestProperty("User-Agent", "LILI8K-Android/0.3 (documentary discovery)")
    try {
        if (connection.responseCode !in 200..299) {
            throw IllegalStateException("Catalogue documentaire indisponible : " + connection.responseCode)
        }
        val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val bindings = root.optJSONObject("results")?.optJSONArray("bindings") ?: return emptyList()
        val seen = mutableSetOf<String>()
        return (0 until bindings.length()).mapNotNull { index ->
            val item = bindings.optJSONObject(index) ?: return@mapNotNull null
            fun value(key: String): String = item.optJSONObject(key)?.optString("value", "").orEmpty()
            val uri = value("item")
            if (uri.isBlank() || !seen.add(uri)) return@mapNotNull null
            DocumentaryItem(
                id = uri.substringAfterLast('/'),
                title = value("itemLabel").ifBlank { "Documentaire sans titre" },
                year = value("date").take(4),
                description = value("itemDescription"),
                image = value("image").takeIf { it.isNotBlank() }?.replace("http://", "https://"),
                url = uri
            )
        }
    } finally {
        connection.disconnect()
    }
}

@Composable
fun DocumentaryScreen(onBack: () -> Unit, sportOnly: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val categories = if (sportOnly) {
        listOf("SPORT", "JOUEURS", "CLUBS", "COMPÉTITIONS", "HISTOIRE")
    } else {
        listOf("NATURE", "HISTOIRE", "SCIENCES", "ESPACE", "EXPLORATION")
    }
    val queries = if (sportOnly) {
        mapOf("SPORT" to "sport", "JOUEURS" to "football", "CLUBS" to "club", "COMPÉTITIONS" to "championnat", "HISTOIRE" to "sport")
    } else {
        mapOf("NATURE" to "nature", "HISTOIRE" to "histoire", "SCIENCES" to "science", "ESPACE" to "espace", "EXPLORATION" to "exploration")
    }
    var category by remember { mutableStateOf(categories.first()) }
    var query by remember { mutableStateOf(queries[categories.first()] ?: "") }
    var results by remember { mutableStateOf<List<DocumentaryItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun search() {
        val term = query.trim()
        if (term.isBlank()) return
        loading = true
        error = ""
        searched = true
        scope.launch {
            try {
                val found = withContext(Dispatchers.IO) { searchDocumentaries(term) }
                results = found
            } catch (e: Exception) {
                results = emptyList()
                error = e.message ?: "Erreur de chargement"
            } finally {
                loading = false
            }
        }
    }

    Column(Modifier.fillMaxSize().background(DocumentaryBg).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("← RETOUR", color = DocumentaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.tvRemoteFocus(if (sportOnly) "SPORT" else "DOCS").clickable { onBack() }.padding(8.dp))
            Spacer(Modifier.width(12.dp))
            Text(if (sportOnly) "DOCUMENTAIRES SPORT" else "DOCUMENTAIRES",
                color = DocumentaryText, fontSize = 19.sp, fontWeight = FontWeight.Black)
        }
        Text(
            if (sportOnly) "Histoires de joueurs, clubs, compétitions et grands moments."
            else "Nature · Histoire · Sciences · Espace · Exploration",
            color = DocumentaryText.copy(alpha = .65f), fontSize = 11.sp
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { item ->
                val active = category == item
                Box(Modifier.clip(RoundedCornerShape(14.dp))
                    .background(if (active) DocumentaryAccent.copy(alpha = .16f) else Color.White.copy(alpha = .05f))
                    .border(1.dp, if (active) DocumentaryAccent else Color.White.copy(alpha = .12f), RoundedCornerShape(14.dp))
                    .tvRemoteFocus(if (sportOnly) "SPORT" else "DOCS").clickable {
                        category = item
                        query = queries[item] ?: item.lowercase()
                        results = emptyList()
                        searched = false
                        error = ""
                    }.padding(horizontal = 9.dp, vertical = 8.dp)) {
                    Text(item, color = if (active) DocumentaryAccent else DocumentaryText,
                        fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Rechercher un documentaire") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = DocumentaryText,
                    unfocusedTextColor = DocumentaryText,
                    focusedBorderColor = DocumentaryAccent,
                    unfocusedBorderColor = Color.White.copy(alpha = .25f),
                    focusedLabelColor = DocumentaryAccent,
                    unfocusedLabelColor = DocumentaryText.copy(alpha = .55f)
                )
            )
            Spacer(Modifier.width(8.dp))
            Button( modifier = Modifier.tvRemoteFocus(if (sportOnly) "SPORT" else "DOCS"),onClick = { search() }, enabled = !loading && query.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = DocumentaryAccent, contentColor = DocumentaryBg)) {
                Text("RECHERCHER", fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DocumentaryAccent)
            }
            error.isNotBlank() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(error, color = DocumentaryText, fontSize = 12.sp)
            }
            results.isNotEmpty() -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(results, key = { it.id }) { item ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = .055f))
                        .border(1.dp, Color.White.copy(alpha = .09f), RoundedCornerShape(12.dp))
                        .tvRemoteFocus(if (sportOnly) "SPORT" else "DOCS").clickable {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url))) }
                        }.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        if (item.image != null) {
                            AsyncImage(model = item.image, contentDescription = item.title,
                                modifier = Modifier.width(72.dp).height(100.dp).clip(RoundedCornerShape(7.dp)),
                                contentScale = ContentScale.Crop)
                        } else {
                            Box(Modifier.width(72.dp).height(100.dp).clip(RoundedCornerShape(7.dp))
                                .background(Color.White.copy(alpha = .08f)), contentAlignment = Alignment.Center) {
                                Text("DOC", color = DocumentaryAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(item.title, color = DocumentaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            if (item.year.isNotBlank()) Text(item.year, color = DocumentaryAccent, fontSize = 10.sp)
                            if (item.description.isNotBlank()) Text(item.description, color = DocumentaryText.copy(alpha = .7f),
                                fontSize = 10.sp, maxLines = 4)
                            Text("OUVRIR LA FICHE WIKIDATA ↗", color = DocumentaryAccent, fontSize = 9.sp)
                        }
                    }
                }
            }
            searched -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucun documentaire trouvé pour cette recherche.", color = DocumentaryText.copy(alpha = .7f), fontSize = 12.sp)
            }
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Choisissez un thème puis lancez la recherche.", color = DocumentaryText.copy(alpha = .65f), fontSize = 12.sp)
            }
        }
        Text("Fiches et métadonnées Wikidata uniquement · Aucun flux vidéo ni droit de diffusion fourni.",
            color = DocumentaryText.copy(alpha = .42f), fontSize = 9.sp)
    }
}
