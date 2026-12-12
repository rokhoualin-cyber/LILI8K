package com.lili8k.app

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val WorldBackground = Color(0xFF07101F)
private val WorldAccent = Color(0xFF4B8DFF)
private val WorldText = Color(0xFFF1F5FA)
private val worldPrimaryTabs = listOf("CHAÎNES", "FILMS", "SÉRIES", "ÉPISODES", "FAVORIS", "SOURCES")

/** Apply the same parental-content policy to global discovery results and saved items. */
internal fun filterWorldAdultContent(entries: List<WorldEntry>, blockAdult: Boolean): List<WorldEntry> {
    if (!blockAdult) return entries
    return entries.filterNot { entry ->
        isAdultContent(
            M3uChannel(
                name = entry.title,
                streamUrl = entry.actionUrl,
                group = entry.kind + " " + entry.details + " " + entry.summary,
                logo = entry.imageUrl.orEmpty()
            )
        )
    }
}

private fun worldPrimaryTab(tab: String): String = when (tab) {
    "ARABES", "FRANÇAIS", "MONDE" -> "CHAÎNES"
    "FILMS GRATUITS" -> "FILMS"
    "SÉRIES GRATUITES" -> "SÉRIES"
    else -> tab
}

private fun worldSubTabs(primary: String): List<Pair<String, String>> = when (primary) {
    "CHAÎNES" -> listOf("CHAÎNES" to "Toutes", "ARABES" to "Arabes", "FRANÇAIS" to "Français", "MONDE" to "International")
    "FILMS" -> listOf("FILMS GRATUITS" to "Gratuits", "FILMS" to "Catalogue")
    "SÉRIES" -> listOf("SÉRIES GRATUITES" to "Gratuites", "SÉRIES" to "Catalogue")
    else -> emptyList()
}

private fun launchWorldUrl(context: android.content.Context, url: String, video: Boolean = false) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        if (video) intent.setDataAndType(Uri.parse(url), "video/*")
        context.startActivity(intent)
    }
}

@Composable
fun WorldDiscoveryScreen(onBack: () -> Unit, initialTab: String = "CHAÎNES") {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("lili8k_world", android.content.Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    var query by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("DZ") }
    var tmdbKey by remember { mutableStateOf(prefs.getString("tmdb_key", "").orEmpty()) }
    var watchmodeKey by remember { mutableStateOf(prefs.getString("watchmode_key", "").orEmpty()) }
    var guideTitle by remember { mutableStateOf("") }
    var playingEntry by remember { mutableStateOf<WorldEntry?>(null) }
    var selectedInfoEntry by remember { mutableStateOf<WorldEntry?>(null) }
    var worldPlaybackError by remember { mutableStateOf<String?>(null) }
    var worldPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var entries by remember { mutableStateOf<List<WorldEntry>>(emptyList()) }
    val blockAdultWorld = remember { context.getSharedPreferences("lili8k_parental", android.content.Context.MODE_PRIVATE).getBoolean("adult_block", false) }
    var favorites by remember { mutableStateOf<List<WorldEntry>>(filterWorldAdultContent(loadWorldFavorites(prefs), blockAdultWorld)) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Sources prêtes à être actualisées.") }
    var requestId by remember { mutableStateOf(0) }

    BackHandler(enabled = playingEntry != null) { playingEntry = null }

    DisposableEffect(playingEntry) {
        val item = playingEntry
        val created = if (item != null && item.kind in setOf("CHANNEL", "FREE_MOVIE", "FREE_SERIES")) {
            val headers = linkedMapOf<String, String>()
            item.referrer?.let { headers["Referer"] = it }
            item.userAgent?.let { headers["User-Agent"] = it }
            headers.putIfAbsent("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
            headers.putIfAbsent("Accept", "video/*,application/vnd.apple.mpegurl,application/dash+xml,audio/*,*/*;q=0.8")
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(headers.remove("User-Agent") ?: "LILI8K-Android/0.5")
                .setAllowCrossProtocolRedirects(true)
                .setDefaultRequestProperties(headers)
            val sourceFactory = DefaultMediaSourceFactory(DefaultDataSource.Factory(context, httpFactory))
            ExoPlayer.Builder(context).setMediaSourceFactory(sourceFactory).build().also { exo ->
                exo.setMediaItem(MediaItem.fromUri(item.actionUrl))
                exo.prepare()
                exo.addListener(object : androidx.media3.common.Player.Listener {
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        worldPlaybackError = "Lecture impossible : ${error.errorCodeName}. Le flux peut être indisponible ou bloqué par sa source."
                    }
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) worldPlaybackError = null
                    }
                })
                exo.playWhenReady = true
            }
        } else null
        worldPlayer = created
        onDispose {
            created?.release()
            if (worldPlayer === created) worldPlayer = null
        }
    }

    fun runLoad(action: suspend () -> List<WorldEntry>) {
        val id = requestId + 1
        requestId = id
        loading = true
        error = ""
        status = "Mise à jour des données…"
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { action() }
                val visibleResult = filterWorldAdultContent(result, blockAdultWorld)
                if (requestId == id) {
                    entries = visibleResult
                    status = visibleResult.size.toString() + " élément(s) récupéré(s)."
                    if (visibleResult.isEmpty()) error = "Aucun élément disponible après application des filtres. Vérifiez la source ou les paramètres de contrôle parental."
                }
            } catch (exception: Exception) {
                if (requestId == id) {
                    error = exception.message ?: "Source momentanément indisponible."
                    status = "Échec de l'actualisation."
                }
            } finally {
                if (requestId == id) loading = false
            }
        }
    }

    fun refreshCurrent() {
        when (tab) {
            "CHAÎNES" -> runLoad { loadWorldChannelsByLanguage("", country) }
            "ARABES" -> runLoad { loadWorldChannelsByLanguage("Arabic") }
            "FRANÇAIS" -> runLoad { loadWorldChannelsByLanguage("French") }
            "MONDE" -> runLoad { loadWorldChannelsByLanguage("") }
            "FILMS GRATUITS" -> runLoad { loadWorldFreeVod("movie") }
            "SÉRIES GRATUITES" -> runLoad { loadWorldFreeVod("series") }
            "FILMS" -> if (query.isNotBlank()) runLoad { searchWorldMovies(query, tmdbKey) }
                else if (tmdbKey.isNotBlank()) runLoad { loadTmdbTrending(tmdbKey) }
                else {
                    entries = emptyList()
                    error = "أدخل اسم فيلم للبحث، أو أضف مفتاح TMDB لعرض الأكثر رواجًا تلقائيًا."
                }
            "SÉRIES" -> if (query.isNotBlank()) runLoad { searchWorldShows(query) }
                else {
                    entries = emptyList()
                    error = "أدخل اسم مسلسل للبحث في الكتالوج العالمي."
                }
            "ÉPISODES" -> runLoad { loadWorldEpisodes(country) }
            "OÙ REGARDER" -> if (query.isNotBlank() && watchmodeKey.isNotBlank()) runLoad { searchWorldAvailability(query, watchmodeKey, country) }
                else { entries = emptyList(); error = "Ajoutez une clé Watchmode dans SOURCES et saisissez un titre." }
            "FAVORIS" -> {
                entries = filterWorldAdultContent(favorites, blockAdultWorld)
                error = if (entries.isEmpty()) "أضف القنوات والأفلام والمسلسلات إلى المفضلة." else ""
            }
            else -> {
                entries = emptyList()
                error = ""
            }
        }
    }

    LaunchedEffect(tab) {
        query = ""
        error = ""
        if (tab != "SOURCES") refreshCurrent()
    }

    fun toggleFavorite(entry: WorldEntry) {
        val updated = if (favorites.any { it.id == entry.id }) favorites.filterNot { it.id == entry.id }
            else favorites + entry
        favorites = updated
        prefs.edit().putString("favorites", JSONArray().apply {
            updated.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id); put("title", item.title); put("details", item.details)
                    put("summary", item.summary); put("image", item.imageUrl ?: "")
                    put("url", item.actionUrl); put("kind", item.kind); put("country", item.country)
                    put("guideUrl", item.guideUrl ?: ""); put("guideChannelId", item.guideChannelId ?: "")
                    put("referrer", item.referrer ?: ""); put("userAgent", item.userAgent ?: "")
                })
            }
        }.toString()).apply()
        if (tab == "FAVORIS") entries = updated
    }

    Box(
        modifier = androidx.compose.ui.Modifier.fillMaxSize().background(WorldBackground)
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹  RETOUR", color = WorldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.tvRemoteFocus("WORLD").clickable { onBack() }.padding(vertical = 8.dp))
                Spacer(Modifier.width(18.dp))
                Text("LILI8K WORLD", color = WorldText, fontSize = 21.sp,
                    fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Spacer(Modifier.weight(1f))
                Text(status, color = WorldText.copy(alpha = .55f), fontSize = 9.sp, maxLines = 1)
            }
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("VOTRE ESPACE DE DÉCOUVERTE", color = WorldText, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text("Télévision, cinéma, séries et épisodes réunis par catégories.", color = WorldText.copy(alpha = .62f), fontSize = 10.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    worldPrimaryTabs.forEach { item ->
                        val selected = worldPrimaryTab(tab) == item
                        Box(
                            Modifier.clip(RoundedCornerShape(11.dp))
                                .background(if (selected) WorldAccent else Color.White.copy(alpha = .055f))
                                .border(1.dp, if (selected) WorldAccent else Color.White.copy(alpha = .13f), RoundedCornerShape(11.dp))
                                .tvRemoteFocus("WORLD").clickable { tab = when (item) {
                                    "CHAÎNES" -> "CHAÎNES"
                                    "FILMS" -> "FILMS GRATUITS"
                                    "SÉRIES" -> "SÉRIES GRATUITES"
                                    else -> item
                                } }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(item, color = if (selected) Color.White else WorldText.copy(alpha = .82f),
                                fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                val activePrimary = worldPrimaryTab(tab)
                val subTabs = worldSubTabs(activePrimary)
                if (subTabs.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        subTabs.forEach { (key, label) ->
                            val selected = tab == key
                            Box(
                                Modifier.clip(RoundedCornerShape(18.dp))
                                    .background(if (selected) WorldAccent.copy(alpha = .18f) else Color.Transparent)
                                    .border(1.dp, if (selected) WorldAccent.copy(alpha = .75f) else Color.White.copy(alpha = .12f), RoundedCornerShape(18.dp))
                                    .tvRemoteFocus("WORLD").clickable { tab = key }
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Text(label, color = if (selected) WorldAccent else WorldText.copy(alpha = .74f),
                                    fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            if (tab == "SOURCES") {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text("CATALOGUES ET SERVICES", color = WorldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Les sources ouvertes fonctionnent sans compte. TMDB et Watchmode nécessitent une clé API personnelle. Les clés restent enregistrées localement sur cet appareil.",
                            color = WorldText.copy(alpha = .72f), fontSize = 11.sp)
                    }
                    item {
                        OutlinedTextField(
                            value = tmdbKey, onValueChange = { tmdbKey = it },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("Clé API TMDB (facultative)", color = WorldText.copy(alpha = .7f)) },
                            colors = worldFieldColors()
                        )
                        Button( modifier = Modifier.tvRemoteFocus("WORLD"),onClick = {
                            prefs.edit().putString("tmdb_key", tmdbKey.trim()).apply()
                            status = if (tmdbKey.isBlank()) "Clé TMDB supprimée." else "Clé TMDB enregistrée sur cet appareil."
                        }, colors = ButtonDefaults.buttonColors(containerColor = WorldAccent, contentColor = WorldBackground)) {
                            Text("ENREGISTRER LA CLÉ")
                        }
                    }
                    item {
                        OutlinedTextField(value = watchmodeKey, onValueChange = { watchmodeKey = it },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("Clé API Watchmode (facultative)", color = WorldText.copy(alpha = .7f)) },
                            colors = worldFieldColors())
                        Button( modifier = Modifier.tvRemoteFocus("WORLD"),onClick = {
                            prefs.edit().putString("watchmode_key", watchmodeKey.trim()).apply()
                            status = if (watchmodeKey.isBlank()) "Clé Watchmode supprimée." else "Clé Watchmode enregistrée sur cet appareil."
                        }, colors = ButtonDefaults.buttonColors(containerColor = WorldAccent, contentColor = WorldBackground)) {
                            Text("ENREGISTRER LA CLÉ")
                        }
                    }
                    item { WorldSourceRow("Nexonic Verified", "Chaînes gratuites vérifiées récemment, triées par langue et pays. Sans abonnement.", "https://github.com/nexonic-technologies/nexonic-iptv") }
                    item { WorldSourceRow("Nexonic Free VOD", "Films et séries en domaine public ou sous licences ouvertes. Les licences non ouvertes sont exclues.", "https://github.com/nexonic-technologies/nexonic-iptv") }
                    item { WorldSourceRow("IPTV-org", "Base ouverte de chaînes, logos et guides XMLTV; disponibilité variable.", "https://github.com/iptv-org/api") }
                    item { WorldSourceRow("TVmaze", "Recherche de séries et calendrier d'épisodes.", "https://www.tvmaze.com/api") }
                    item { WorldSourceRow("TMDB", "Films tendance, affiches et métadonnées après configuration de la clé API.", "https://developer.themoviedb.org/") }
                    item { WorldSourceRow("Wikidata", "Métadonnées de films en solution de repli, sans flux vidéo.", "https://query.wikidata.org/") }
                    item { WorldSourceRow("Stremio", "Catalogue et flux uniquement via les extensions compatibles et autorisées.", "https://stremio.github.io/stremio-addon-sdk/") }
                    item { WorldSourceRow("Watchmode", "Recherche des services où regarder un titre selon le pays, après configuration de la clé API.", "https://api.watchmode.com/docs") }
                    item {
                        Text("Les catalogues ne garantissent pas les droits de diffusion. Les flux ne sont ouverts que si une URL est fournie par la source; certains liens peuvent être géobloqués ou indisponibles.",
                            color = WorldText.copy(alpha = .48f), fontSize = 9.sp)
                    }
                }
            } else {
                if (tab in setOf("CHAÎNES", "ARABES", "FRANÇAIS", "MONDE", "ÉPISODES")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (tab == "CHAÎNES" || tab == "ÉPISODES") OutlinedTextField(
                            value = country, onValueChange = { country = it.uppercase().take(2) },
                            modifier = Modifier.width(105.dp), singleLine = true,
                            label = { Text("Pays ISO", color = WorldText.copy(alpha = .7f)) },
                            colors = worldFieldColors()
                        )
                        if (tab == "CHAÎNES") {
                            OutlinedTextField(value = query, onValueChange = { query = it },
                                modifier = Modifier.weight(1f), singleLine = true,
                                label = { Text("Nom de la chaîne", color = WorldText.copy(alpha = .7f)) },
                                colors = worldFieldColors())
                        } else {
                            Text(if (tab == "ÉPISODES") "Calendrier du jour" else "Flux gratuits · sans abonnement",
                                color = WorldText.copy(alpha = .7f), fontSize = 11.sp,
                                modifier = Modifier.weight(1f))
                        }
                        Button( modifier = Modifier.tvRemoteFocus("WORLD"),onClick = { refreshCurrent() },
                            colors = ButtonDefaults.buttonColors(containerColor = WorldAccent, contentColor = WorldBackground)) {
                            Text("ACTUALISER", fontSize = 9.sp)
                        }
                    }
                } else if (tab == "FILMS" || tab == "SÉRIES" || tab == "OÙ REGARDER") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = query, onValueChange = { query = it },
                            modifier = Modifier.weight(1f), singleLine = true,
                            label = { Text(when (tab) { "FILMS" -> "Titre du film"; "SÉRIES" -> "Titre de la série"; else -> "Film ou série à localiser" }, color = WorldText.copy(alpha = .7f)) },
                            colors = worldFieldColors()
                        )
                        Button( modifier = Modifier.tvRemoteFocus("WORLD"),onClick = { refreshCurrent() },
                            colors = ButtonDefaults.buttonColors(containerColor = WorldAccent, contentColor = WorldBackground)) {
                            Text(if (tab == "OÙ REGARDER") "TROUVER" else "RECHERCHER", fontSize = 9.sp)
                        }
                    }
                    if (tab == "OÙ REGARDER" && watchmodeKey.isBlank()) {
                        Text("La recherche des plateformes nécessite votre clé API Watchmode.", color = WorldText.copy(alpha = .52f), fontSize = 9.sp)
                    }
                    if (tab == "FILMS" && tmdbKey.isBlank()) {
                        Text("Sans clé TMDB, la recherche utilise Wikidata. Pour les tendances automatiques, configurez TMDB dans SOURCES.",
                            color = WorldText.copy(alpha = .52f), fontSize = 9.sp)
                    }
                } else if (tab == "FAVORIS") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("VOS ÉLÉMENTS ENREGISTRÉS", color = WorldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("EFFACER TOUT", color = WorldText.copy(alpha = .65f), fontSize = 9.sp,
                            modifier = Modifier.tvRemoteFocus("WORLD").clickable {
                                favorites = emptyList()
                                entries = emptyList()
                                prefs.edit().remove("favorites").apply()
                            }.padding(6.dp))
                    }
                }

                if (tab in setOf("CHAÎNES", "ARABES", "FRANÇAIS", "MONDE") && guideTitle.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("GUIDE TV : " + guideTitle, color = WorldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("RETOUR AUX CHAÎNES", color = WorldText, fontSize = 9.sp,
                            modifier = Modifier.tvRemoteFocus("WORLD").clickable { guideTitle = ""; refreshCurrent() }.padding(6.dp))
                    }
                }
                if (loading) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = WorldAccent)
                    }
                } else if (error.isNotBlank()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(error, color = WorldText.copy(alpha = .78f), fontSize = 12.sp)
                    }
                } else if (entries.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Aucun élément à afficher. Actualisez ou lancez une recherche.",
                            color = WorldText.copy(alpha = .65f), fontSize = 12.sp)
                    }
                } else {
                    val channelGrid = tab in setOf("CHAÎNES", "ARABES", "FRANÇAIS", "MONDE")
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (channelGrid) 112.dp else 190.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (channelGrid) 9.dp else 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (channelGrid) 9.dp else 10.dp)
                    ) {
                        items(entries, key = { it.id }) { entry ->
                            if (entry.kind == "CHANNEL") {
                                Column(
                                    Modifier.fillMaxWidth().height(142.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF101D31))
                                        .border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(16.dp))
                                        .tvRemoteFocus("WORLD").clickable { worldPlaybackError = null; playingEntry = entry }
                                        .padding(horizontal = 8.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth().weight(1f)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(Color.White.copy(alpha = .07f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (entry.imageUrl != null) {
                                            AsyncImage(entry.imageUrl, contentDescription = entry.title,
                                                modifier = Modifier.fillMaxSize().padding(7.dp),
                                                contentScale = ContentScale.Fit)
                                        } else {
                                            Text("TV", color = WorldAccent, fontSize = 22.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                    Text(entry.title, color = WorldText, fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold, maxLines = 1)
                                    Row(verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("▶ REGARDER", color = WorldAccent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        Text(if (favorites.any { it.id == entry.id }) "★" else "☆",
                                            color = WorldAccent, fontSize = 13.sp,
                                            modifier = Modifier.tvRemoteFocus("WORLD").clickable { toggleFavorite(entry) }.padding(horizontal = 2.dp))
                                    }
                                    if (entry.guideUrl != null && entry.guideChannelId != null) {
                                        Text("GUIDE TV", color = WorldText.copy(alpha = .62f), fontSize = 7.sp,
                                            modifier = Modifier.tvRemoteFocus("WORLD").clickable {
                                                val channelId = entry.guideChannelId.orEmpty()
                                                val guideUrl = entry.guideUrl.orEmpty()
                                                guideTitle = entry.title
                                                runLoad { loadWorldEpg(channelId, guideUrl) }
                                            })
                                    }
                                }
                            } else {
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = .055f))
                                        .border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(14.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (entry.imageUrl != null) {
                                        AsyncImage(entry.imageUrl, contentDescription = entry.title,
                                            modifier = Modifier.fillMaxWidth().height(150.dp)
                                                .clip(RoundedCornerShape(9.dp)), contentScale = ContentScale.Crop)
                                    } else {
                                        Box(Modifier.fillMaxWidth().height(104.dp).background(Color.White.copy(alpha = .08f),
                                            RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                                            Text("LILI8K", color = WorldAccent, fontSize = 10.sp)
                                        }
                                    }
                                    Text(entry.title, color = WorldText, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                                    if (entry.details.isNotBlank()) Text(entry.details, color = WorldAccent, fontSize = 9.sp, maxLines = 2)
                                    if (entry.summary.isNotBlank()) Text(entry.summary.take(150), color = WorldText.copy(alpha = .7f), fontSize = 10.sp, maxLines = 3)
                                    Text(
                                        when (entry.kind) {
                                            "FREE_MOVIE", "FREE_SERIES" -> "REGARDER GRATUITEMENT ▶"
                                            "FILM" -> "FICHE DU FILM"
                                            "AVAILABILITY" -> "OUVRIR LA PLATEFORME ↗"
                                            "EPG" -> "SOURCE DU GUIDE ↗"
                                            else -> "OUVRIR LA FICHE ↗"
                                        },
                                        color = WorldAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.tvRemoteFocus("WORLD").clickable {
                                            when (entry.kind) {
                                                "FREE_MOVIE", "FREE_SERIES" -> { worldPlaybackError = null; playingEntry = entry }
                                                "FILM" -> selectedInfoEntry = entry
                                                else -> launchWorldUrl(context, entry.actionUrl)
                                            }
                                        }.padding(vertical = 5.dp)
                                    )
                                    if (entry.kind in setOf("FREE_MOVIE", "FREE_SERIES") && entry.country.startsWith("http")) {
                                        Text("SOURCE / LICENCE ↗", color = WorldText.copy(alpha = .72f), fontSize = 8.sp,
                                            modifier = Modifier.tvRemoteFocus("WORLD").clickable { launchWorldUrl(context, entry.country) }.padding(vertical = 3.dp))
                                    }
                                    Text(if (favorites.any { it.id == entry.id }) "★" else "☆", color = WorldAccent,
                                        fontSize = 20.sp, modifier = Modifier.align(Alignment.End).tvRemoteFocus("WORLD").clickable { toggleFavorite(entry) }.padding(4.dp))
                                }
                            }
                        }
                    }
                }
                Text("Chaînes gratuites publiques et VOD en domaine public/licences ouvertes uniquement. Aucun abonnement ni contournement de géoblocage.",
                    color = WorldText.copy(alpha = .4f), fontSize = 8.sp)
            }
        }
    }

    selectedInfoEntry?.let { info ->
        AlertDialog(
            onDismissRequest = { selectedInfoEntry = null },
            title = { Text(info.title) },
            text = { Text(info.details + "\n\n" + info.summary + "\n\nCe catalogue fournit des informations sur le film, pas un flux vidéo. Pour regarder dans l’application, choisissez un titre dans FILMS GRATUITS lorsque son lien vidéo direct est disponible.") },
            confirmButton = { TextButton( modifier = Modifier.tvRemoteFocus("WORLD"),onClick = { selectedInfoEntry = null }) { Text("FERMER") } }
        )
    }

    if (playingEntry != null) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            val activePlayer = worldPlayer
            if (activePlayer != null) {
                AndroidView(
                    factory = { viewContext -> PlayerView(viewContext).apply { useController = true; player = activePlayer } },
                    modifier = Modifier.fillMaxSize(),
                    update = { it.player = activePlayer }
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = WorldAccent)
                }
            }
            Column(Modifier.align(Alignment.TopStart).padding(14.dp)) {
                Text("‹  FERMER LE LECTEUR", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = .55f))
                        .tvRemoteFocus("WORLD").clickable { playingEntry = null }.padding(12.dp))
                Text(playingEntry?.title.orEmpty(), color = Color.White, fontSize = 11.sp,
                    modifier = Modifier.padding(start = 8.dp, top = 6.dp))
                worldPlaybackError?.let { message ->
                    Text(message, color = Color(0xFFFFC4C4), fontSize = 12.sp,
                        modifier = Modifier.padding(start = 8.dp, top = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun worldFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = WorldText, unfocusedTextColor = WorldText,
    focusedBorderColor = WorldAccent, unfocusedBorderColor = WorldText.copy(alpha = .35f),
    cursorColor = WorldAccent
)

@Composable
private fun WorldSourceRow(name: String, description: String, url: String) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = .05f)).tvRemoteFocus("WORLD").clickable { launchWorldUrl(context, url) }
            .padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(name, color = WorldText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(description, color = WorldText.copy(alpha = .7f), fontSize = 10.sp)
        Text("DOCUMENTATION ↗", color = WorldAccent, fontSize = 9.sp)
    }
}

private fun loadWorldFavorites(prefs: android.content.SharedPreferences): List<WorldEntry> {
    val raw = prefs.getString("favorites", null) ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            WorldEntry(
                id = item.optString("id"), title = item.optString("title"),
                details = item.optString("details"), summary = item.optString("summary"),
                imageUrl = item.optString("image").takeIf { it.startsWith("http") },
                actionUrl = item.optString("url"), kind = item.optString("kind"),
                country = item.optString("country"),
                guideUrl = item.optString("guideUrl").takeIf { it.startsWith("http") },
                guideChannelId = item.optString("guideChannelId").takeIf { it.isNotBlank() },
                referrer = item.optString("referrer").takeIf { it.isNotBlank() },
                userAgent = item.optString("userAgent").takeIf { it.isNotBlank() }
            )
        }
    }.getOrDefault(emptyList())
}
