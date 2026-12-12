package com.lili8k.app

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.paint
import coil.compose.rememberAsyncImagePainter
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.security.MessageDigest

private val BrowserBg = Color(0xFF07101F)
private val BrowserText = Color(0xFFF1F5FA)
private val BrowserAccent = Color(0xFF4B8DFF)

private fun sectionPhoto(section: String): String = when (section.uppercase()) {
    "LIVE TV", "TV LIVE", "LIVE" ->
        "https://images.unsplash.com/photo-1519608487953-e999c86e7455?auto=format&fit=crop&fm=jpg&q=92&w=3840&h=2160"
    "FILMS", "FILM" ->
        "https://images.unsplash.com/photo-1440404653325-ab127d49abc1?auto=format&fit=crop&fm=jpg&q=92&w=3840&h=2160"
    "SERIES", "SERIE" ->
        "https://images.unsplash.com/photo-1485846234645-a62644f84728?auto=format&fit=crop&fm=jpg&q=92&w=3840&h=2160"
    "KIDS" -> "https://images.unsplash.com/photo-1503454537195-1dcabb73ffb9?auto=format&fit=crop&fm=jpg&q=92&w=3840&h=2160"
    "SPORT" -> "https://images.unsplash.com/photo-1461896836934-ffe607ba8211?auto=format&fit=crop&fm=jpg&q=92&w=3840&h=2160"
    "REPLAY" -> "https://images.unsplash.com/photo-1519608487953-e999c86e7455?auto=format&fit=crop&fm=jpg&q=92&w=3840&h=2160"
    else -> "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?auto=format&fit=crop&fm=jpg&q=90&w=3840"
}

private fun sectionBackground(section: String): List<Color> = when (section.uppercase()) {
    "LIVE TV", "LIVE" -> listOf(Color(0xFF071B2B), Color(0xFF102F46), Color(0xFF07101F))
    "FILMS" -> listOf(Color(0xFF24101C), Color(0xFF4A1D31), Color(0xFF07101F))
    "SERIES" -> listOf(Color(0xFF17132F), Color(0xFF30245B), Color(0xFF07101F))
    "KIDS" -> listOf(Color(0xFF102A2A), Color(0xFF1E5147), Color(0xFF07101F))
    "SPORT" -> listOf(Color(0xFF182B18), Color(0xFF31512B), Color(0xFF07101F))
    "REPLAY" -> listOf(Color(0xFF252014), Color(0xFF514126), Color(0xFF07101F))
    else -> listOf(BrowserBg, Color(0xFF17132F), BrowserBg)
}

@Composable
fun ChannelBrowserScreen(section: String, onBack: () -> Unit, platformBrand: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var channels by remember { mutableStateOf<List<M3uChannel>>(emptyList()) }
    var parentChannels by remember { mutableStateOf<List<M3uChannel>?>(null) }
    var selectedIndex by remember { mutableIntStateOf(-1) }
    var query by remember { mutableStateOf("") }
    var favorites by remember { mutableStateOf(loadFavoriteUrls(context)) }
    var showFavorites by remember { mutableStateOf(false) }
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var sortAlphabetically by remember { mutableStateOf(false) }
    var epgPrograms by remember { mutableStateOf<List<EpgProgram>>(emptyList()) }
    var epgStatus by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Chargement de la playlist…") }
    var loading by remember { mutableStateOf(true) }
    var platformCatalogFallback by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf("") }
    var showAdultPinDialog by remember { mutableStateOf(false) }
    var adultPinInput by remember { mutableStateOf("") }
    var adultPinMessage by remember { mutableStateOf("") }
    var adultPinPendingIndex by remember { mutableIntStateOf(-1) }
    var adultPinUnlockedIndex by remember { mutableIntStateOf(-1) }
    var showFullScreenPlayer by remember { mutableStateOf(false) }
    var fullScreenControlsVisible by remember { mutableStateOf(true) }
    var lastStreamUrl by remember { mutableStateOf("") }
    var lastHistoryKey by remember { mutableStateOf("") }
    val player = remember { ExoPlayer.Builder(context).build() }
    LaunchedEffect(showFullScreenPlayer, fullScreenControlsVisible) {
        if (showFullScreenPlayer && fullScreenControlsVisible) {
            delay(3_500L)
            fullScreenControlsVisible = false
        }
    }
    LaunchedEffect(player) {
        val preferences = context.getSharedPreferences("lili8k_player", Context.MODE_PRIVATE)
        player.setPlaybackSpeed(preferences.getFloat("speed", 1f).coerceIn(0.5f, 2f))
        val audioLanguage = preferences.getString("audio_language", "").orEmpty().ifBlank { null }
        val subtitleLanguage = preferences.getString("subtitle_language", "").orEmpty().ifBlank { null }
        val subtitlesEnabled = preferences.getBoolean("subtitles_enabled", true)
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setPreferredAudioLanguage(audioLanguage)
            .setPreferredTextLanguage(subtitleLanguage)
            .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, !subtitlesEnabled)
            .build()
    }
    val browserFocusRequester = remember { FocusRequester() }
    val channelListState = rememberLazyListState()
    val savedBrowserSources = remember(context) { allBrowserSubscriptions(context) }
    var selectedSubscriptionKey by remember { mutableStateOf("ALL") }
    var showWatchPartyDialog by remember { mutableStateOf(false) }
    var watchPartyInput by remember { mutableStateOf("") }
    var watchPartyCode by remember { mutableStateOf("") }
    var watchPartyToken by remember { mutableStateOf("") }
    var watchPartyHost by remember { mutableStateOf(false) }
    var watchPartyStatus by remember { mutableStateOf("") }
    var watchPartyLastUpdate by remember { mutableLongStateOf(0L) }

    BackHandler {
        when {
            showFullScreenPlayer -> showFullScreenPlayer = false
            parentChannels != null -> {
                channels = parentChannels!!
                parentChannels = null
                selectedIndex = -1
                query = ""
                selectedGroup = null
                showFavorites = false
            }
            else -> onBack()
        }
    }

    LaunchedEffect(Unit) { browserFocusRequester.requestFocus() }

    LaunchedEffect(section, platformBrand, selectedSubscriptionKey) {
        loading = true
        channels = emptyList()
        parentChannels = null
        platformCatalogFallback = false
        selectedIndex = -1
        selectedGroup = null
        query = ""
        showFavorites = false
        epgPrograms = emptyList()
        epgStatus = ""
        playbackError = ""
        showFullScreenPlayer = false
        player.stop()
        try {
            val sources = if (selectedSubscriptionKey == "ALL") savedBrowserSources
                else savedBrowserSources.filter { it.key == selectedSubscriptionKey }
            if (sources.isEmpty()) {
                status = "Aucun abonnement enregistré. Ajoutez une source dans les paramètres."
            } else {
                val results = withContext(Dispatchers.IO) {
                    coroutineScope { sources.map { source -> async(Dispatchers.IO) { source to runCatching { loadChannelsForSource(source, section) } } }.awaitAll() }
                }
                val loadedChannels = results.flatMap { (_, result) -> result.getOrDefault(emptyList()) }
                    .distinctBy { browserChannelIdentity(it) }
                channels = loadedChannels
                if (platformBrand != null) {
                    channels = channels.filter { isPlatformCatalogMatch(it, platformBrand) }
                    platformCatalogFallback = false
                }
                // Adult entries remain visible. PIN is checked only when playback is requested.
                val failedSources = results.count { it.second.isFailure }
                status = when {
                    channels.isEmpty() && platformBrand != null -> "Aucun contenu identifié pour $platformBrand dans votre abonnement."
                    channels.isEmpty() && section == "REPLAY" && sources.none { it.type == "XTREAM" } -> "Le Replay nécessite un abonnement Xtream compatible."
                    channels.isEmpty() && section == "REPLAY" -> "Aucune chaîne avec Replay activé sur les abonnements sélectionnés."
                    channels.isEmpty() && failedSources == sources.size -> "Impossible de charger les abonnements sélectionnés : " + (results.firstOrNull()?.second?.exceptionOrNull()?.message ?: "erreur inconnue")
                    channels.isEmpty() -> "Aucun élément dans cette catégorie."
                    failedSources > 0 -> "${channels.size} éléments disponibles — $failedSources source(s) indisponible(s)"
                    else -> "${channels.size} éléments disponibles"
                }
            }
        } catch (e: Exception) {
            status = "Impossible de charger les abonnements : ${e.message ?: "erreur inconnue"}"
        } finally {
            loading = false
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playbackError = when (error.errorCode) {
                    androidx.media3.common.PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ->
                        "Connexion réseau interrompue. Vérifiez Internet ; si le fournisseur bloque ce flux dans votre région, vérifiez si un VPN est nécessaire."
                    androidx.media3.common.PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
                    androidx.media3.common.PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ->
                        "Flux multimédia invalide ou format non pris en charge."
                    else -> "Lecture impossible (" + error.errorCodeName + "). Vérifiez le lien ou contactez le fournisseur."
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // Sauvegarde périodique de la position pour reprendre les films et épisodes.
    LaunchedEffect(section, selectedIndex, channels) {
        if (section in listOf("FILMS", "SERIES") && selectedIndex in channels.indices) {
            val historyKey = channels[selectedIndex].streamUrl
            while (true) {
                delay(5_000)
                val position = player.currentPosition
                val duration = player.duration
                if (position > 15_000 && duration > 0) {
                    savePlaybackPosition(context, historyKey, position, duration)
                }
            }
        }
    }


    fun playSelectedStream(streamUrl: String, historyKey: String = streamUrl) {
        val currentAdultIndex = selectedIndex
        if (currentAdultIndex in channels.indices && isAdultContent(channels[currentAdultIndex]) && adultPinUnlockedIndex != currentAdultIndex) {
            adultPinPendingIndex = currentAdultIndex
            adultPinInput = ""
            adultPinMessage = ""
            showAdultPinDialog = true
            return
        }
        playbackError = ""
        lastStreamUrl = streamUrl
        lastHistoryKey = historyKey
        player.setMediaItem(MediaItem.fromUri(streamUrl))
        if (section in listOf("FILMS", "SERIES")) {
            val resumeAt = loadPlaybackPosition(context, historyKey)
            if (resumeAt > 15_000) player.seekTo(resumeAt)
        }
        player.prepare()
        player.play()
    }

    fun playChannelAt(index: Int) {
        val item = channels.getOrNull(index) ?: return
        if (isAdultContent(item) && adultPinUnlockedIndex != index) {
            adultPinPendingIndex = index
            adultPinInput = ""
            adultPinMessage = ""
            showAdultPinDialog = true
            return
        }
        selectedIndex = index
        epgPrograms = emptyList()
        val source = item.browserSource() ?: latestBrowserSubscription(context)
        val raw = item.streamUrl
        if (raw.startsWith("stalker-channel://") || raw.startsWith("stalker-vod://") ||
            raw.startsWith("stalker-series://") || raw.startsWith("xtream-replay://")) {
            scope.launch {
                loading = true
                try {
                    val resolved = withContext(Dispatchers.IO) {
                        when {
                            raw.startsWith("stalker-channel://") -> {
                                require(source?.type == "STALKER") { "Compte Stalker introuvable." }
                                StalkerImporter.resolveStream(StalkerAccount(source.server, source.mac), raw.removePrefix("stalker-channel://"))
                            }
                            raw.startsWith("stalker-vod://") -> {
                                require(source?.type == "STALKER") { "Compte Stalker introuvable." }
                                StalkerImporter.resolveVodStream(StalkerAccount(source.server, source.mac), raw.removePrefix("stalker-vod://"))
                            }
                            raw.startsWith("stalker-series://") -> {
                                require(source?.type == "STALKER") { "Compte Stalker introuvable." }
                                StalkerImporter.resolveSeriesStream(StalkerAccount(source.server, source.mac), raw.removePrefix("stalker-series://"))
                            }
                            else -> {
                                require(source?.type == "XTREAM") { "Compte Xtream introuvable." }
                                XtreamImporter.buildReplayUrl(
                                    XtreamAccount(source.server, source.username, source.password),
                                    raw.removePrefix("xtream-replay://"),
                                    minOf(2, item.archiveHours.takeIf { it > 0 } ?: 2)
                                )
                            }
                        }
                    }
                    playSelectedStream(resolved, raw)
                } catch (e: Exception) {
                    status = "Lecture impossible : ${e.message ?: "erreur inconnue"}"
                } finally {
                    loading = false
                }
            }
        } else if (raw.isBlank()) {
            status = "Flux vidéo indisponible pour cet élément."
        } else {
            playSelectedStream(raw)
        }
    }

    LaunchedEffect(watchPartyCode, watchPartyToken, watchPartyHost, channels, selectedIndex) {
        if (watchPartyCode.isBlank() || watchPartyToken.isBlank()) return@LaunchedEffect
        val credentials = WatchPartyCredentials(watchPartyCode, watchPartyToken)
        while (true) {
            try {
                if (watchPartyHost) {
                    val current = channels.getOrNull(selectedIndex)
                    if (current != null) {
                        WatchPartyClient.update(credentials, current.name, current.name.trim().lowercase(),
                            player.currentPosition, player.isPlaying)
                    }
                } else {
                    val state = WatchPartyClient.poll(credentials)
                    if (state.updatedAt != watchPartyLastUpdate) {
                        val target = channels.indexOfFirst {
                            it.name.equals(state.title, ignoreCase = true) ||
                                it.name.trim().lowercase() == state.mediaKey
                        }
                        if (target >= 0 && selectedIndex != target) playChannelAt(target)
                        else if (target < 0 && state.title.isNotBlank()) {
                            watchPartyStatus = "ابحث عن القناة «${state.title}» في اشتراكك حتى تتم المزامنة."
                        }
                        if (target >= 0) {
                            if (kotlin.math.abs(player.currentPosition - state.positionMs) > 2500L) player.seekTo(state.positionMs)
                            if (state.isPlaying && !player.isPlaying) player.play()
                            if (!state.isPlaying && player.isPlaying) player.pause()
                        }
                        watchPartyLastUpdate = state.updatedAt
                    }
                }
            } catch (e: Exception) {
                watchPartyStatus = e.message ?: "انقطع اتصال المشاهدة الجماعية."
            }
            delay(1500L)
        }
    }

    val groups = remember(channels) { channels.map { it.group }.filter { it.isNotBlank() }.distinct().sorted() }
    val visibleChannels = remember(channels, query, favorites, showFavorites, selectedGroup, sortAlphabetically) {
        val filtered = channels.filter { channel ->
            (selectedGroup == null || channel.group == selectedGroup) &&
                (!showFavorites || favorites.contains(favoriteKey(channel.streamUrl))) &&
                (query.isBlank() || channel.name.contains(query, ignoreCase = true) || channel.group.contains(query, ignoreCase = true))
        }
        if (sortAlphabetically) filtered.sortedBy { it.name.lowercase() } else filtered
    }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(sectionBackground(section)))
            .paint(
                painter = rememberAsyncImagePainter(sectionPhoto(section)),
                contentScale = ContentScale.Crop,
                alpha = 0.34f
            )
            .padding(16.dp)
            .focusRequester(browserFocusRequester)
            .focusable()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                var backFocused by remember { mutableStateOf(false) }
                Box(
                    Modifier.size(46.dp).clip(CircleShape)
                        .background(if (backFocused) Color(0x66B8860B) else Color(0x553A5360))
                        .border(if (backFocused) 3.dp else 1.dp,
                            if (backFocused) Color(0xFFFFD36A) else Color(0x6688BFB0), CircleShape)
                        .onFocusChanged { backFocused = it.isFocused }.tvRemoteFocus(section).focusable()
                        .tvRemoteFocus(section).clickable { onBack() },
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) { Text("←", color = if (backFocused) Color(0xFFFFD36A) else BrowserText, fontSize = 30.sp) }
                Spacer(Modifier.width(12.dp))
                if (platformBrand != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(platformBrand, color = streamingBrandColor(platformBrand), fontSize = 25.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black, letterSpacing = 1.2.sp)
                        Text("CONTENUS IDENTIFIÉS DANS VOTRE PLAYLIST", color = BrowserText.copy(alpha = .72f), fontSize = 9.sp, letterSpacing = 1.sp)
                    }
                } else {
                    Text(section.replace("_", " ").uppercase(), color = BrowserText, fontSize = 22.sp)
                }
            }
        }
        parentChannels?.let { previous ->
            Text("← RETOUR AUX SÉRIES", color = BrowserAccent,
                modifier = Modifier.tvRemoteFocus(section).clickable {
                    channels = previous
                    parentChannels = null
                    selectedIndex = -1
                    query = ""
                    selectedGroup = null
                    showFavorites = false
                    status = "${channels.size} séries disponibles"
                }.padding(vertical = 8.dp))
        }
        if (channels.isEmpty() || status.contains("impossible", ignoreCase = true) ||
            status.contains("indisponible", ignoreCase = true) ||
            status.contains("interrompue", ignoreCase = true)) {
            Text(status, color = BrowserText.copy(alpha = .7f), fontSize = 12.sp)
        }
        if (selectedIndex >= 0 && selectedIndex < channels.size) {
            AndroidView(
                factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = true } },
                update = { it.player = player },
                modifier = Modifier.fillMaxWidth().height(210.dp).padding(top = 10.dp)
                    .clip(RoundedCornerShape(24.dp)).background(Color.Black)
            )
            IconButton(
                onClick = { showFullScreenPlayer = true },
                modifier = Modifier.size(42.dp).background(Color(0x553A5360), CircleShape)
                    .border(1.dp, Color(0x6688BFB0), CircleShape)
            .tvRemoteFocus(section)) { Text("⛶", color = BrowserAccent, fontSize = 22.sp) }
            if (showFullScreenPlayer) {
                Dialog(
                    onDismissRequest = { showFullScreenPlayer = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(
                        Modifier.fillMaxSize().background(Color.Black).clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { fullScreenControlsVisible = true }
                    ) {
                        AndroidView(
                            factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = true } },
                            update = { it.player = player },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (fullScreenControlsVisible) {
                            IconButton(
                                onClick = { showFullScreenPlayer = false },
                                modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd).padding(12.dp)
                                    .size(44.dp).background(Color(0xAA17202A), CircleShape)
                                    .border(1.dp, BrowserAccent.copy(alpha = .75f), CircleShape)
                            .tvRemoteFocus(section)) { Text("×", color = BrowserAccent, fontSize = 25.sp) }
                            Row(
                            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                                .padding(bottom = 22.dp)
                                .background(Color(0xAA10141C), RoundedCornerShape(28.dp))
                                .border(1.dp, BrowserAccent.copy(alpha = .55f), RoundedCornerShape(28.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                IconButton( modifier = Modifier.tvRemoteFocus(section),
                                    onClick = { if (selectedIndex > 0) playChannelAt(selectedIndex - 1) },
                                enabled = selectedIndex > 0
                                ) { Text("‹ PRÉCÉDENT", color = if (selectedIndex > 0) BrowserText else BrowserText.copy(alpha = .35f), fontSize = 12.sp) }
                                IconButton( modifier = Modifier.tvRemoteFocus(section),
                                    onClick = { if (selectedIndex < channels.lastIndex) playChannelAt(selectedIndex + 1) },
                                    enabled = selectedIndex < channels.lastIndex
                                ) { Text("SUIVANT ›", color = if (selectedIndex < channels.lastIndex) BrowserAccent else BrowserText.copy(alpha = .35f), fontSize = 12.sp) }
                                IconButton( modifier = Modifier.tvRemoteFocus(section),onClick = { showWatchPartyDialog = true }) {
                                    Text("👥", color = BrowserAccent, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
            Text(channels[selectedIndex].name, color = BrowserText, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
            if (playbackError.isNotBlank()) {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(playbackError, color = Color(0xFFFFC4C4), fontSize = 12.sp)
                    TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                        if (lastStreamUrl.isNotBlank()) playSelectedStream(lastStreamUrl, lastHistoryKey)
                    }) { Text("RÉESSAYER LA LECTURE", color = BrowserAccent) }
                }
            }
            if (section in listOf("FILMS", "SERIES")) {
                TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                    channels.getOrNull(selectedIndex)?.let { item ->
                        clearPlaybackPosition(context, item.streamUrl)
                        player.seekTo(0)
                        status = "Lecture reprise depuis le début."
                    }
                }) { Text("RECOMMENCER DEPUIS LE DÉBUT", color = BrowserAccent) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (selectedIndex > 0) playChannelAt(selectedIndex - 1) },
                    enabled = selectedIndex > 0,
                    modifier = Modifier.size(44.dp).background(Color(0x553A5360), CircleShape)
                        .border(1.dp, Color(0x6688BFB0), CircleShape)
                .tvRemoteFocus(section)) { Text("‹", color = BrowserText, fontSize = 28.sp) }
                IconButton(
                    onClick = { if (selectedIndex < channels.lastIndex) playChannelAt(selectedIndex + 1) },
                    enabled = selectedIndex < channels.lastIndex,
                    modifier = Modifier.size(44.dp).background(Color(0x553A5360), CircleShape)
                        .border(1.dp, Color(0x6688BFB0), CircleShape)
                .tvRemoteFocus(section)) { Text("›", color = BrowserText, fontSize = 28.sp) }
                IconButton(
                    onClick = { player.pause(); selectedIndex = -1; epgPrograms = emptyList() },
                    modifier = Modifier.size(44.dp).background(Color(0x553A5360), CircleShape)
                        .border(1.dp, BrowserAccent.copy(alpha = .75f), CircleShape)
                .tvRemoteFocus(section)) { Text("×", color = BrowserAccent, fontSize = 24.sp) }
            }
            if (section in listOf("LIVE TV", "LIVE")) {
                TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                    val current = channels.getOrNull(selectedIndex)
                    val source = current?.browserSource() ?: latestBrowserSubscription(context)
                    if (source?.type != "XTREAM" || current == null) {
                        epgStatus = "Guide TV disponible pour les chaînes Live Xtream."
                    } else {
                        val streamId = current.streamUrl.substringAfterLast("/").substringBefore(".")
                        scope.launch {
                            epgStatus = "Chargement du guide TV…"
                            try {
                                epgPrograms = withContext(Dispatchers.IO) {
                                    XtreamImporter.loadShortEpg(
                                        XtreamAccount(source.server, source.username, source.password), streamId
                                    )
                                }
                                epgStatus = if (epgPrograms.isEmpty()) "Aucun programme EPG fourni par le serveur."
                                    else "${epgPrograms.size} programmes à venir"
                            } catch (e: Exception) {
                                epgStatus = "Guide TV indisponible : ${e.message ?: "erreur"}"
                            }
                        }
                    }
                }) { Text("GUIDE TV / EPG", color = BrowserAccent) }
            }
            if (epgStatus.isNotBlank()) Text(epgStatus, color = BrowserText.copy(alpha = .75f), fontSize = 11.sp)
            epgPrograms.forEach { program ->
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(program.title, color = BrowserText, fontSize = 12.sp)
                    Text("${program.start} – ${program.end}", color = BrowserAccent, fontSize = 10.sp)
                    if (program.description.isNotBlank()) Text(program.description, color = BrowserText.copy(alpha = .65f), fontSize = 10.sp, maxLines = 2)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
            FilterChip(selected = !showFavorites, onClick = { showFavorites = false }, shape = CircleShape, label = { Text("TOUS") })
            FilterChip(selected = showFavorites, onClick = { showFavorites = true }, shape = CircleShape, label = { Text("FAVORIS") })
            FilterChip(
                selected = sortAlphabetically,
                onClick = { sortAlphabetically = !sortAlphabetically },
                shape = CircleShape,
                label = { Text(if (sortAlphabetically) "TRI A-Z" else "ORDRE SOURCE") }
            )
        }
        if (savedBrowserSources.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                item {
                    FilterChip(selected = selectedSubscriptionKey == "ALL", onClick = { selectedSubscriptionKey = "ALL" },
                        shape = CircleShape, label = { Text("TOUS LES ABONNEMENTS") })
                }
                items(savedBrowserSources) { source ->
                    val label = source.name.ifBlank { source.type + " · " + source.server.substringAfterLast('/').ifBlank { source.server } }
                    FilterChip(selected = selectedSubscriptionKey == source.key, onClick = { selectedSubscriptionKey = source.key },
                        shape = CircleShape, label = { Text(label, maxLines = 1) })
                }
            }
        }
        if (groups.isNotEmpty()) {
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedGroup == null,
                        onClick = { selectedGroup = null },
                        shape = CircleShape,
                        label = { Text("TOUTES LES CATÉGORIES") }
                    )
                }
                items(groups) { group ->
                    FilterChip(
                        selected = selectedGroup == group,
                        onClick = { selectedGroup = if (selectedGroup == group) null else group },
                        shape = CircleShape,
                        label = { Text(group, maxLines = 1) }
                    )
                }
            }
        }
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text("Rechercher") }, singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrowserAccent,
                unfocusedBorderColor = Color(0x557F8B9A),
                focusedLabelColor = BrowserAccent,
                unfocusedLabelColor = BrowserText.copy(alpha = .65f),
                cursorColor = BrowserAccent,
                focusedTextColor = BrowserText,
                unfocusedTextColor = BrowserText
            ),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )
        if (loading) {
            CircularProgressIndicator(color = BrowserAccent)
        } else if (visibleChannels.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 28.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
            ) {
                Text(
                    if (channels.isEmpty()) "Aucun contenu disponible."
                    else "Aucun résultat pour ces filtres.",
                    color = BrowserText,
                    fontSize = 14.sp
                )
                TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                    query = ""
                    selectedGroup = null
                    showFavorites = false
                    sortAlphabetically = false
                }) {
                    Text("EFFACER LES FILTRES", color = BrowserAccent)
                }
            }
        } else {
            LazyColumn(state = channelListState, modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visibleChannels, key = { it.streamUrl }) { channel ->
                    val isPosterSection = section.uppercase() in listOf("FILMS", "SERIES")
                    val channelIndex = channels.indexOf(channel)
                    val isPlayingChannel = channelIndex == selectedIndex
                    var rowFocused by remember(channel.streamUrl) { mutableStateOf(false) }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(
                                when { isPlayingChannel -> Color(0x664B8DFF); rowFocused -> Color(0x55B8860B); else -> Color(0xB8101B2B) },
                                RoundedCornerShape(16.dp)
                            )
                            .border(
                                if (rowFocused || isPlayingChannel) 2.dp else 1.dp,
                                if (isPlayingChannel) Color(0xFF4B8DFF) else if (rowFocused) Color(0xFFFFD36A) else Color(0x557F9AB8),
                                RoundedCornerShape(16.dp)
                            )
                            .onFocusChanged { rowFocused = it.isFocused }
                            .tvRemoteFocus(section).clickable {
                                val index = channels.indexOf(channel)
                                if (channel.streamUrl.startsWith("xtream-replay://")) {
                                    val source = channel.browserSource() ?: latestBrowserSubscription(context)
                                    if (source?.type != "XTREAM") {
                                        status = "Le Replay est disponible avec un abonnement Xtream compatible."
                                    } else {
                                        scope.launch {
                                            loading = true
                                            try {
                                                val stream = withContext(Dispatchers.IO) {
                                                    XtreamImporter.buildReplayUrl(
                                                        XtreamAccount(source.server, source.username, source.password),
                                                        channel.streamUrl.removePrefix("xtream-replay://"),
                                                        minOf(2, channel.archiveHours.takeIf { it > 0 } ?: 2)
                                                    )
                                                }
                                                selectedIndex = index
                                                playSelectedStream(stream, channel.streamUrl)
                                                status = "Replay lancé : retour de ${minOf(2, channel.archiveHours.takeIf { it > 0 } ?: 2)} h, selon l'archive du fournisseur."
                                            } catch (e: Exception) {
                                                status = "Replay indisponible : ${e.message ?: "erreur inconnue"}"
                                            } finally {
                                                loading = false
                                            }
                                        }
                                    }
                                } else if (channel.streamUrl.startsWith("xtream-series://")) {
                                    val seriesId = channel.streamUrl.removePrefix("xtream-series://")
                                    val source = channel.browserSource() ?: latestBrowserSubscription(context)
                                    if (source?.type != "XTREAM") {
                                        status = "Compte Xtream introuvable."
                                    } else {
                                        scope.launch {
                                            loading = true
                                            try {
                                                val episodes = withContext(Dispatchers.IO) {
                                                    XtreamImporter.loadEpisodes(
                                                        XtreamAccount(source.server, source.username, source.password), seriesId
                                                    )
                                                }
                                                parentChannels = channels
                                                // Keep every episode in the catalogue; playback itself enforces the PIN.
                                                channels = source.tag(episodes)
                                                selectedIndex = -1
                                                query = ""
                                                selectedGroup = null
                                                showFavorites = false
                                                status = "${channels.size} épisodes disponibles — ${channel.name}"
                                            } catch (e: Exception) {
                                                status = "Impossible de charger les épisodes : ${e.message ?: "erreur inconnue"}"
                                            } finally {
                                                loading = false
                                            }
                                        }
                                    }
                                } else if (channel.streamUrl.startsWith("stalker-series://")) {
                                    val source = channel.browserSource() ?: latestBrowserSubscription(context)
                                    if (source?.type != "STALKER") {
                                        status = "Compte Stalker introuvable."
                                    } else {
                                        scope.launch {
                                            loading = true
                                            try {
                                                val stream = withContext(Dispatchers.IO) {
                                                    StalkerImporter.resolveSeriesStream(
                                                        StalkerAccount(source.server, source.mac),
                                                        channel.streamUrl.removePrefix("stalker-series://")
                                                    )
                                                }
                                                selectedIndex = index
                                                playSelectedStream(stream, channel.streamUrl)
                                            } catch (e: Exception) {
                                                status = "Lecture de la série impossible : " + (e.message ?: "erreur inconnue")
                                            } finally {
                                                loading = false
                                            }
                                        }
                                    }
                                } else if (channel.streamUrl.startsWith("stalker-vod://")) {
                                    val source = channel.browserSource() ?: latestBrowserSubscription(context)
                                    if (source?.type != "STALKER") {
                                        status = "Compte Stalker introuvable."
                                    } else {
                                        scope.launch {
                                            loading = true
                                            try {
                                                val stream = withContext(Dispatchers.IO) {
                                                    StalkerImporter.resolveVodStream(
                                                        StalkerAccount(source.server, source.mac),
                                                        channel.streamUrl.removePrefix("stalker-vod://")
                                                    )
                                                }
                                                selectedIndex = index
                                                playSelectedStream(stream, channel.streamUrl)
                                            } catch (e: Exception) {
                                                status = "Lecture du film impossible : ${e.message ?: "erreur inconnue"}"
                                            } finally {
                                                loading = false
                                            }
                                        }
                                    }
                                } else if (channel.streamUrl.startsWith("stalker-channel://")) {
                                    val source = channel.browserSource() ?: latestBrowserSubscription(context)
                                    if (source?.type != "STALKER") {
                                        status = "Compte Stalker introuvable."
                                    } else {
                                        scope.launch {
                                            loading = true
                                            try {
                                                val stream = withContext(Dispatchers.IO) {
                                                    StalkerImporter.resolveStream(
                                                        StalkerAccount(source.server, source.mac),
                                                        channel.streamUrl.removePrefix("stalker-channel://")
                                                    )
                                                }
                                                selectedIndex = index
                                                playSelectedStream(stream, channel.streamUrl)
                                            } catch (e: Exception) {
                                                status = "Lecture Stalker impossible : ${e.message ?: "erreur inconnue"}"
                                            } finally {
                                                loading = false
                                            }
                                        }
                                    }
                                } else if (channel.streamUrl.isBlank()) {
                                    status = "Flux vidéo indisponible pour cet élément."
                                } else {
                                    selectedIndex = index
                                    playSelectedStream(channel.streamUrl)
                                }
                            }.padding(horizontal = 12.dp, vertical = if (isPosterSection) 8.dp else 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        if (channel.logo.isNotBlank()) {
                            AsyncImage(
                                model = channel.logo,
                                contentDescription = channel.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .then(
                                        if (isPosterSection) Modifier.size(width = 64.dp, height = 90.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                        else Modifier.size(46.dp).clip(CircleShape)
                                    )
                            )
                        } else {
                            Box(
                                Modifier
                                    .then(
                                        if (isPosterSection) Modifier.size(width = 72.dp, height = 104.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                        else Modifier.size(62.dp).clip(CircleShape)
                                    )
                                    .background(
                                        Brush.radialGradient(listOf(Color(0xFF315A58), Color(0xFF111B2B))),
                                        if (isPosterSection) RoundedCornerShape(14.dp) else CircleShape
                                    ),
                                contentAlignment = androidx.compose.ui.Alignment.Center
                            ) {
                                Text("▶", color = BrowserAccent, fontSize = 16.sp)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(channel.name, color = if (isPlayingChannel) Color(0xFFBBD5FF) else BrowserText, fontSize = 13.sp, maxLines = 1, fontWeight = if (isPlayingChannel) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium)
                            if (!isPosterSection && channel.group.isNotBlank()) Text(channel.group, color = BrowserText.copy(alpha = .58f), fontSize = 10.sp, maxLines = 1)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val key = favoriteKey(channel.streamUrl)
                            Text(
                                if (favorites.contains(key)) "★" else "☆",
                                color = BrowserAccent,
                                modifier = Modifier.tvRemoteFocus(section).clickable {
                                    favorites = if (favorites.contains(key)) favorites - key
                                    else favorites + key
                                    saveFavoriteUrls(context, favorites)
                                }
                            )
                            Text("▶", color = BrowserAccent)
                        }
                    }
                }
            }
        }
    if (showAdultPinDialog) {
        AlertDialog(
            onDismissRequest = { showAdultPinDialog = false; adultPinInput = ""; adultPinPendingIndex = -1 },
            title = { Text("Code PIN requis") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saisissez le code PIN pour ouvrir ce contenu.")
                    OutlinedTextField(
                        value = adultPinInput,
                        onValueChange = { adultPinInput = it.filter(Char::isDigit).take(8) },
                        label = { Text("Code PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    if (adultPinMessage.isNotBlank()) Text(adultPinMessage, color = Color(0xFFFF8A8A))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val prefs = context.getSharedPreferences("lili8k_parental", Context.MODE_PRIVATE)
                    val savedHash = prefs.getString("pin_hash", "").orEmpty()
                    if (savedHash.isBlank()) {
                        adultPinMessage = "Aucun PIN configuré. Définissez-le dans Paramètres > Sécurité."
                    } else if (!verifyParentalPin(adultPinInput, savedHash)) {
                        adultPinMessage = "Code PIN incorrect."
                    } else {
                        if (!savedHash.startsWith("pbkdf2-sha1" + 36.toChar())) {
                            prefs.edit().putString("pin_hash", hashParentalPin(adultPinInput)).apply()
                        }
                        val allowedIndex = adultPinPendingIndex
                        adultPinUnlockedIndex = allowedIndex
                        showAdultPinDialog = false
                        adultPinInput = ""
                        adultPinPendingIndex = -1
                        if (allowedIndex >= 0) playChannelAt(allowedIndex)
                    }
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { showAdultPinDialog = false; adultPinInput = ""; adultPinPendingIndex = -1 }) { Text("Annuler") } }
        )
    }

    if (showWatchPartyDialog) {
        AlertDialog(
            onDismissRequest = { showWatchPartyDialog = false },
            title = { Text("مشاهدة جماعية", color = BrowserText, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (watchPartyCode.isNotBlank()) {
                        Text("رمز الدعوة", color = BrowserAccent, fontSize = 12.sp)
                        Text(watchPartyCode, color = BrowserText, fontSize = 27.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black)
                        Text(if (watchPartyHost) "أنت المضيف. سيُزامَن التشغيل والتوقف وتقديم المقطع مع الضيوف." else "أنت متصل كضيف. يجب أن يتوفر المحتوى نفسه في اشتراكك للمزامنة.",
                            color = BrowserText.copy(alpha = .75f), fontSize = 11.sp)
                    } else {
                        Text("أنشئ جلسة للقناة الحالية أو أدخل رمز المضيف للانضمام.", color = BrowserText, fontSize = 12.sp)
                        OutlinedTextField(value = watchPartyInput, onValueChange = { watchPartyInput = it.uppercase().take(8) },
                            label = { Text("رمز الجلسة") }, singleLine = true)
                    }
                    if (watchPartyStatus.isNotBlank()) Text(watchPartyStatus, color = Color(0xFFFFD08A), fontSize = 11.sp)
                }
            },
            confirmButton = {
                if (watchPartyCode.isNotBlank()) {
                    TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "انضم إلى جلسة المشاهدة الجماعية في LILI8K. رمز الجلسة: $watchPartyCode")
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "مشاركة الدعوة")) }
                    }) { Text("مشاركة الرمز") }
                } else {
                    Row {
                        TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                            val current = channels.getOrNull(selectedIndex)
                            if (current == null) {
                                watchPartyStatus = "شغّل قناة أو فيلمًا أولًا ثم أنشئ الجلسة."
                            } else scope.launch {
                                runCatching { WatchPartyClient.create(current.name, current.name.trim().lowercase()) }
                                    .onSuccess {
                                        watchPartyCode = it.roomCode
                                        watchPartyToken = it.token
                                        watchPartyHost = true
                                        watchPartyStatus = "تم إنشاء الجلسة. شارك الرمز مع أصدقائك."
                                    }
                                    .onFailure { watchPartyStatus = it.message ?: "تعذّر إنشاء الجلسة." }
                            }
                        }) { Text("إنشاء جلسة") }
                        TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                            if (watchPartyInput.length != 8) watchPartyStatus = "أدخل رمزًا من 8 أحرف."
                            else scope.launch {
                                runCatching { WatchPartyClient.join(watchPartyInput) }
                                    .onSuccess {
                                        watchPartyCode = it.roomCode
                                        watchPartyToken = it.token
                                        watchPartyHost = false
                                        watchPartyStatus = "تم الانضمام. جارٍ انتظار مزامنة المضيف."
                                    }
                                    .onFailure { watchPartyStatus = it.message ?: "تعذّر الانضمام." }
                            }
                        }) { Text("انضمام") }
                    }
                }
            },
            dismissButton = {
                Row {
                    if (watchPartyCode.isNotBlank()) TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                        scope.launch { runCatching { WatchPartyClient.leave(WatchPartyCredentials(watchPartyCode, watchPartyToken)) } }
                        watchPartyCode = ""; watchPartyToken = ""; watchPartyHost = false; watchPartyLastUpdate = 0L
                        watchPartyStatus = "تم مغادرة الجلسة."
                    }) { Text("مغادرة") }
                    TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = { showWatchPartyDialog = false }) { Text("إغلاق") }
                }
            },
            containerColor = Color(0xFF101D30)
        )
    }

    }
}

internal fun isPlatformCatalogMatch(channel: M3uChannel, platformBrand: String): Boolean {
    val metadata = (channel.name + " " + channel.group).lowercase()
    val aliases = when (platformBrand.uppercase()) {
        "NETFLIX" -> listOf("netflix")
        "PRIME VIDEO" -> listOf("prime video", "primevideo", "amazon prime")
        "DISNEY+" -> listOf("disney", "disney+")
        "MAX" -> listOf("max", "hbo max", "hbomax")
        "APPLE TV" -> listOf("apple tv", "appletv")
        "PARAMOUNT+" -> listOf("paramount")
        "HULU" -> listOf("hulu")
        "PEACOCK" -> listOf("peacock")
        "CRUNCHYROLL" -> listOf("crunchyroll")
        "YOUTUBE" -> listOf("youtube")
        "TUBI" -> listOf("tubi")
        "PLUTO TV" -> listOf("pluto tv", "plutotv", "pluto")
        "PLEX" -> listOf("plex")
        "RAKUTEN TV" -> listOf("rakuten tv", "rakutentv")
        "STREMIO" -> listOf("stremio")
        "ROKU" -> listOf("roku channel", "roku")
        "OSN+" -> listOf("osn+", "osn plus", "osnplus")
        "CANAL+" -> listOf("canal+", "canal plus", "canalplus")
        else -> listOf(platformBrand.lowercase())
    }
    return aliases.any { alias -> metadata.contains(alias) }
}

internal fun favoriteKey(streamUrl: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(streamUrl.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

private fun loadFavoriteUrls(context: Context): Set<String> {
    val prefs = context.getSharedPreferences("lili8k_favorites", Context.MODE_PRIVATE)
    val raw = prefs.getString("urls", "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        val stored = (0 until array.length())
            .map { array.optString(it) }
            .filter { it.isNotBlank() }
        // Older versions stored full stream URLs, which can contain provider credentials.
        // Convert them to SHA-256 fingerprints and immediately remove the plaintext URLs.
        val fingerprints = stored.map { value ->
            if (value.matches(Regex("[0-9a-fA-F]{64}"))) value.lowercase()
            else favoriteKey(value)
        }.toSet()
        if (fingerprints != stored.toSet()) {
            val migrated = JSONArray()
            fingerprints.forEach { migrated.put(it) }
            prefs.edit().putString("urls", migrated.toString()).apply()
        }
        fingerprints
    } catch (_: Exception) { emptySet() }
}

private fun saveFavoriteUrls(context: Context, fingerprints: Set<String>) {
    val array = JSONArray()
    fingerprints.forEach { array.put(it) }
    context.getSharedPreferences("lili8k_favorites", Context.MODE_PRIVATE)
        .edit().putString("urls", array.toString()).apply()
}

internal data class BrowserSubscription(
    val type: String, val server: String, val username: String, val password: String, val mac: String,
    val name: String = ""
) {
    val key: String get() = listOf(type.uppercase(), server.trim().trimEnd('/').lowercase(), username.trim(), mac.trim().uppercase()).joinToString("|")
}

internal fun BrowserSubscription.tag(channels: List<M3uChannel>): List<M3uChannel> = channels.map { channel ->
    channel.copy(sourceType = type, sourceServer = server, sourceUsername = username, sourcePassword = password, sourceMac = mac)
}

internal fun M3uChannel.browserSource(): BrowserSubscription? =
    if (sourceType.isBlank() || sourceServer.isBlank()) null else BrowserSubscription(sourceType, sourceServer, sourceUsername, sourcePassword, sourceMac)

internal fun browserChannelIdentity(channel: M3uChannel): String = listOf(
    channel.sourceType.uppercase(), channel.sourceServer.trim().trimEnd('/').lowercase(),
    channel.sourceUsername.trim(), channel.sourceMac.trim().uppercase(), channel.streamUrl
).joinToString("|")

internal fun allBrowserSubscriptions(context: Context): List<BrowserSubscription> {
    val prefs = context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE)
    val encrypted = prefs.getString("items_secure", null)
    val raw = if (encrypted != null) runCatching { SubscriptionVault.decrypt(context, encrypted) }.getOrElse { return emptyList() }
        else prefs.getString("items", "[]") ?: "[]"
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val type = item.optString("type").uppercase()
            val server = item.optString("server").trim()
            if (type !in listOf("M3U", "M3U8", "XTREAM", "STALKER") || server.isBlank()) null
            else BrowserSubscription(type, server, item.optString("username"), item.optString("password"), item.optString("mac"), item.optString("name"))
        }
    }.getOrDefault(emptyList())
}

internal fun latestBrowserSubscription(context: Context): BrowserSubscription? {
    val prefs = context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE)
    val sources = allBrowserSubscriptions(context)
    val activeKey = prefs.getString("active_subscription_key", "").orEmpty()
    val activeServer = prefs.getString("active_server", "").orEmpty()
    return sources.lastOrNull { activeKey.isNotBlank() && it.key == activeKey }
        ?: sources.lastOrNull { it.server == activeServer } ?: sources.lastOrNull()
}

internal fun loadChannelsForSource(source: BrowserSubscription, section: String): List<M3uChannel> {
    val loaded = when (source.type.uppercase()) {
        "M3U", "M3U8" -> {
            val parsed = M3uImporter.downloadAndParse(source.server)
            when (section.uppercase()) {
                "REPLAY" -> emptyList()
                "FILMS" -> parsed.channels.filter { isFilm(it) }
                "SERIES" -> parsed.channels.filter { isSeries(it) }
                else -> parsed.channels.filterNot { isFilm(it) || isSeries(it) }
            }
        }
        "XTREAM" -> if (section.uppercase() == "REPLAY") XtreamImporter.loadReplayChannels(XtreamAccount(source.server, source.username, source.password))
            else XtreamImporter.load(XtreamAccount(source.server, source.username, source.password), section.uppercase())
        "STALKER" -> when (section.uppercase()) {
            "LIVE TV", "LIVE", "KIDS", "SPORT" -> StalkerImporter.loadChannels(StalkerAccount(source.server, source.mac))
            "FILMS" -> StalkerImporter.loadVodMovies(StalkerAccount(source.server, source.mac))
            "SERIES" -> StalkerImporter.loadSeries(StalkerAccount(source.server, source.mac))
            else -> emptyList()
        }
        else -> emptyList()
    }
    val filtered = when (section.uppercase()) {
        "KIDS" -> loaded.filter { isKidsContent(it) }
        "SPORT" -> loaded.filter { isSportContent(it) }
        else -> loaded
    }
    return source.tag(filtered)
}

internal suspend fun loadHomeCatalog(context: Context, section: String): List<M3uChannel> = withContext(Dispatchers.IO) {
    val blockAdult = context.getSharedPreferences("lili8k_parental", Context.MODE_PRIVATE).getBoolean("adult_block", false)
    allBrowserSubscriptions(context).flatMap { source -> runCatching { loadChannelsForSource(source, section) }.getOrDefault(emptyList()) }
        .distinctBy { browserChannelIdentity(it) }
        .let { filterHomeSection(it, section, blockAdult) }
}
internal fun filterHomeSection(
    channels: List<M3uChannel>,
    section: String,
    blockAdult: Boolean
): List<M3uChannel> {
    val safeCatalog = filterAdultContent(channels, blockAdult)
    return when (section.uppercase()) {
        "SPORT" -> safeCatalog.filter { isSportContent(it) }
        "KIDS" -> safeCatalog.filter { isKidsContent(it) }
        else -> safeCatalog
    }
}

internal fun isFilm(channel: M3uChannel): Boolean {
    val type = normalizeIptvLabel(channel.contentType.trim())
    if (type in listOf("movie", "movies", "film", "films", "vod", "video", "vod movie", "vod_movie")) return true
    if (type in listOf("series", "serie", "tv", "show", "episode", "series vod")) return false
    val label = normalizeIptvLabel(channel.group + " " + channel.name)
    if (listOf("movie", "movies", "film", "filmler", "sinema", "vod", "cinema", "أفلام", "افلام", "فيلم")
        .any { label.contains(normalizeIptvLabel(it)) }) return true
    val url = channel.streamUrl.lowercase()
    val extension = url.substringBefore('?').substringAfterLast('/').substringAfterLast('.', "")
    return url.contains("/movie/") || url.contains("/vod/") ||
        extension in setOf("mp4", "mkv", "avi", "mov", "m4v", "wmv")
}

private fun isSeries(channel: M3uChannel): Boolean {
    val type = channel.contentType.trim().lowercase()
    if (type in listOf("series", "serie", "tv show", "shows", "episode")) return true
    if (type in listOf("movie", "movies", "film", "films", "vod", "video")) return false
    val label = normalizeIptvLabel(channel.group + " " + channel.name)
    return listOf("series", "serie", "tv show", "saison", "season", "episode", "dizi", "diziler", "bolum", "sezon", "مسلسل", "مسلسلات", "موسم", "حلقة")
        .any { label.contains(normalizeIptvLabel(it)) }
}

internal fun filterAdultContent(channels: List<M3uChannel>, blockAdult: Boolean): List<M3uChannel> =
    // Compatibility wrapper: never remove adult entries from a playlist. The PIN gate protects playback.
    channels

internal fun isAdultContent(channel: M3uChannel): Boolean {
    // Filtrage basé sur les libellés fournis par la playlist uniquement.
    val label = (channel.name + " " + channel.group).lowercase()
        .replace('_', ' ')
        .replace('-', ' ')
    val markers = listOf(
        "adult", "adults", "adult channel", "adult only", "18+", "18 plus",
        "18 ans", "18 years", "xxx", "porn", "porno", "pornographic",
        "erotic", "erotique", "erotica", "hentai", "playboy", "blue movie",
        "uncensored", "mature content", "explicit content",
        "contenu adulte", "pour adultes", "réservé aux adultes",
        "interdit aux moins de 18", "déconseillé aux moins de 18",
        "للكبار", "للبالغين", "للكبار فقط", "للبالغين فقط",
        "ممنوع للاطفال", "ممنوع للأطفال", "افلام للكبار",
        "أفلام للكبار", "اباحي", "إباحي", "جنس", "سكس"
    )
    if (markers.any { marker -> label.contains(marker) }) return true
    return Regex("""(^|\s)(x{2,}|18\s*\+|xxx)(\s|$)""", RegexOption.IGNORE_CASE)
        .containsMatchIn(label)
}

 
internal fun isKidsContent(channel: M3uChannel): Boolean {
    val label = (channel.name + " " + channel.group).lowercase()
        .replace('_', ' ')
        .replace('-', ' ')
    return listOf(
        "kids", "kid", "children", "cartoon", "animation", "jeunesse", "enfant",
        "dessin animé", "dessins animés", "child", "junior", "disney junior",
        "أطفال", "اطفال", "للأطفال", "للاطفال", "طفل", "كرتون", "رسوم متحركة",
        "براعم", "طيور الجنة", "ماجد", "cocuk", "cocuklar", "cizgi film"
    ).any { label.contains(it) }
}

internal fun isSportContent(channel: M3uChannel): Boolean {
    val label = (channel.name + " " + channel.group).lowercase()
        .replace('_', ' ')
        .replace('-', ' ')
    return listOf(
        "sport", "sports", "football", "soccer", "tennis", "basket", "basketball",
        "rugby", "formula 1", "formula1", "f1", "motorsport", "cricket", "volleyball",
        "رياضة", "رياضية", "رياضي", "كرة القدم", "كرة السلة", "كرة اليد", "spor", "futbol", "basketbol",
        "كرة الطائرة", "تنس", "مصارعة", "سباق", "فورمولا"
    ).any { label.contains(it) }
}


internal fun playbackPositionStorageKey(streamKey: String): String =
    "position_v2_" + MessageDigest.getInstance("SHA-256")
        .digest(streamKey.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

private fun legacyPlaybackPositionStorageKey(streamKey: String): String =
    "position_${streamKey.hashCode()}"

private fun loadPlaybackPosition(context: Context, streamKey: String): Long {
    val prefs = context.getSharedPreferences("lili8k_playback_history", Context.MODE_PRIVATE)
    val key = playbackPositionStorageKey(streamKey)
    val saved = prefs.getLong(key, -1L)
    if (saved >= 0L) return saved
    val legacyKey = legacyPlaybackPositionStorageKey(streamKey)
    val legacyPosition = prefs.getLong(legacyKey, 0L)
    if (legacyPosition > 0L) {
        prefs.edit().putLong(key, legacyPosition).remove(legacyKey).apply()
    }
    return legacyPosition
}

private fun savePlaybackPosition(context: Context, streamKey: String, position: Long, duration: Long) {
    val prefs = context.getSharedPreferences("lili8k_playback_history", Context.MODE_PRIVATE)
    val key = playbackPositionStorageKey(streamKey)
    val legacyKey = legacyPlaybackPositionStorageKey(streamKey)
    val editor = prefs.edit().remove(legacyKey)
    if (duration > 0 && position >= duration - 10_000) {
        editor.remove(key).apply()
    } else {
        editor.putLong(key, position).apply()
    }
}

private fun clearPlaybackPosition(context: Context, streamKey: String) {
    val prefs = context.getSharedPreferences("lili8k_playback_history", Context.MODE_PRIVATE)
    prefs.edit()
        .remove(playbackPositionStorageKey(streamKey))
        .remove(legacyPlaybackPositionStorageKey(streamKey))
        .apply()
}


internal fun moveBrowserSelection(currentIndex: Int, delta: Int, itemCount: Int): Int {
    if (itemCount <= 0) return -1
    if (currentIndex !in 0 until itemCount) return if (delta < 0) itemCount - 1 else 0
    return (currentIndex + delta).coerceIn(0, itemCount - 1)
}
)) prefs.edit().putString("pin_hash", hashParentalPin(adultPinInput)).apply()
                        val allowedIndex = adultPinPendingIndex
                        adultPinUnlockedIndex = allowedIndex
                        showAdultPinDialog = false
                        adultPinInput = ""
                        adultPinPendingIndex = -1
                        if (allowedIndex >= 0) playChannelAt(allowedIndex)
                    }
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { showAdultPinDialog = false; adultPinInput = ""; adultPinPendingIndex = -1 }) { Text("Annuler") } }
        )
    }

    if (showWatchPartyDialog) {
        AlertDialog(
            onDismissRequest = { showWatchPartyDialog = false },
            title = { Text("مشاهدة جماعية", color = BrowserText, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (watchPartyCode.isNotBlank()) {
                        Text("رمز الدعوة", color = BrowserAccent, fontSize = 12.sp)
                        Text(watchPartyCode, color = BrowserText, fontSize = 27.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black)
                        Text(if (watchPartyHost) "أنت المضيف. سيُزامَن التشغيل والتوقف وتقديم المقطع مع الضيوف." else "أنت متصل كضيف. يجب أن يتوفر المحتوى نفسه في اشتراكك للمزامنة.",
                            color = BrowserText.copy(alpha = .75f), fontSize = 11.sp)
                    } else {
                        Text("أنشئ جلسة للقناة الحالية أو أدخل رمز المضيف للانضمام.", color = BrowserText, fontSize = 12.sp)
                        OutlinedTextField(value = watchPartyInput, onValueChange = { watchPartyInput = it.uppercase().take(8) },
                            label = { Text("رمز الجلسة") }, singleLine = true)
                    }
                    if (watchPartyStatus.isNotBlank()) Text(watchPartyStatus, color = Color(0xFFFFD08A), fontSize = 11.sp)
                }
            },
            confirmButton = {
                if (watchPartyCode.isNotBlank()) {
                    TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "انضم إلى جلسة المشاهدة الجماعية في LILI8K. رمز الجلسة: $watchPartyCode")
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "مشاركة الدعوة")) }
                    }) { Text("مشاركة الرمز") }
                } else {
                    Row {
                        TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                            val current = channels.getOrNull(selectedIndex)
                            if (current == null) {
                                watchPartyStatus = "شغّل قناة أو فيلمًا أولًا ثم أنشئ الجلسة."
                            } else scope.launch {
                                runCatching { WatchPartyClient.create(current.name, current.name.trim().lowercase()) }
                                    .onSuccess {
                                        watchPartyCode = it.roomCode
                                        watchPartyToken = it.token
                                        watchPartyHost = true
                                        watchPartyStatus = "تم إنشاء الجلسة. شارك الرمز مع أصدقائك."
                                    }
                                    .onFailure { watchPartyStatus = it.message ?: "تعذّر إنشاء الجلسة." }
                            }
                        }) { Text("إنشاء جلسة") }
                        TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                            if (watchPartyInput.length != 8) watchPartyStatus = "أدخل رمزًا من 8 أحرف."
                            else scope.launch {
                                runCatching { WatchPartyClient.join(watchPartyInput) }
                                    .onSuccess {
                                        watchPartyCode = it.roomCode
                                        watchPartyToken = it.token
                                        watchPartyHost = false
                                        watchPartyStatus = "تم الانضمام. جارٍ انتظار مزامنة المضيف."
                                    }
                                    .onFailure { watchPartyStatus = it.message ?: "تعذّر الانضمام." }
                            }
                        }) { Text("انضمام") }
                    }
                }
            },
            dismissButton = {
                Row {
                    if (watchPartyCode.isNotBlank()) TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = {
                        scope.launch { runCatching { WatchPartyClient.leave(WatchPartyCredentials(watchPartyCode, watchPartyToken)) } }
                        watchPartyCode = ""; watchPartyToken = ""; watchPartyHost = false; watchPartyLastUpdate = 0L
                        watchPartyStatus = "تم مغادرة الجلسة."
                    }) { Text("مغادرة") }
                    TextButton( modifier = Modifier.tvRemoteFocus(section),onClick = { showWatchPartyDialog = false }) { Text("إغلاق") }
                }
            },
            containerColor = Color(0xFF101D30)
        )
    }

    }
}

internal fun isPlatformCatalogMatch(channel: M3uChannel, platformBrand: String): Boolean {
    val metadata = (channel.name + " " + channel.group).lowercase()
    val aliases = when (platformBrand.uppercase()) {
        "NETFLIX" -> listOf("netflix")
        "PRIME VIDEO" -> listOf("prime video", "primevideo", "amazon prime")
        "DISNEY+" -> listOf("disney", "disney+")
        "MAX" -> listOf("max", "hbo max", "hbomax")
        "APPLE TV" -> listOf("apple tv", "appletv")
        "PARAMOUNT+" -> listOf("paramount")
        "HULU" -> listOf("hulu")
        "PEACOCK" -> listOf("peacock")
        "CRUNCHYROLL" -> listOf("crunchyroll")
        "YOUTUBE" -> listOf("youtube")
        "TUBI" -> listOf("tubi")
        "PLUTO TV" -> listOf("pluto tv", "plutotv", "pluto")
        "PLEX" -> listOf("plex")
        "RAKUTEN TV" -> listOf("rakuten tv", "rakutentv")
        "STREMIO" -> listOf("stremio")
        "ROKU" -> listOf("roku channel", "roku")
        "OSN+" -> listOf("osn+", "osn plus", "osnplus")
        "CANAL+" -> listOf("canal+", "canal plus", "canalplus")
        else -> listOf(platformBrand.lowercase())
    }
    return aliases.any { alias -> metadata.contains(alias) }
}

internal fun favoriteKey(streamUrl: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(streamUrl.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

private fun loadFavoriteUrls(context: Context): Set<String> {
    val prefs = context.getSharedPreferences("lili8k_favorites", Context.MODE_PRIVATE)
    val raw = prefs.getString("urls", "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        val stored = (0 until array.length())
            .map { array.optString(it) }
            .filter { it.isNotBlank() }
        // Older versions stored full stream URLs, which can contain provider credentials.
        // Convert them to SHA-256 fingerprints and immediately remove the plaintext URLs.
        val fingerprints = stored.map { value ->
            if (value.matches(Regex("[0-9a-fA-F]{64}"))) value.lowercase()
            else favoriteKey(value)
        }.toSet()
        if (fingerprints != stored.toSet()) {
            val migrated = JSONArray()
            fingerprints.forEach { migrated.put(it) }
            prefs.edit().putString("urls", migrated.toString()).apply()
        }
        fingerprints
    } catch (_: Exception) { emptySet() }
}

private fun saveFavoriteUrls(context: Context, fingerprints: Set<String>) {
    val array = JSONArray()
    fingerprints.forEach { array.put(it) }
    context.getSharedPreferences("lili8k_favorites", Context.MODE_PRIVATE)
        .edit().putString("urls", array.toString()).apply()
}

internal data class BrowserSubscription(
    val type: String, val server: String, val username: String, val password: String, val mac: String,
    val name: String = ""
) {
    val key: String get() = listOf(type.uppercase(), server.trim().trimEnd('/').lowercase(), username.trim(), mac.trim().uppercase()).joinToString("|")
}

internal fun BrowserSubscription.tag(channels: List<M3uChannel>): List<M3uChannel> = channels.map { channel ->
    channel.copy(sourceType = type, sourceServer = server, sourceUsername = username, sourcePassword = password, sourceMac = mac)
}

internal fun M3uChannel.browserSource(): BrowserSubscription? =
    if (sourceType.isBlank() || sourceServer.isBlank()) null else BrowserSubscription(sourceType, sourceServer, sourceUsername, sourcePassword, sourceMac)

internal fun browserChannelIdentity(channel: M3uChannel): String = listOf(
    channel.sourceType.uppercase(), channel.sourceServer.trim().trimEnd('/').lowercase(),
    channel.sourceUsername.trim(), channel.sourceMac.trim().uppercase(), channel.streamUrl
).joinToString("|")

internal fun allBrowserSubscriptions(context: Context): List<BrowserSubscription> {
    val prefs = context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE)
    val encrypted = prefs.getString("items_secure", null)
    val raw = if (encrypted != null) runCatching { SubscriptionVault.decrypt(context, encrypted) }.getOrElse { return emptyList() }
        else prefs.getString("items", "[]") ?: "[]"
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val type = item.optString("type").uppercase()
            val server = item.optString("server").trim()
            if (type !in listOf("M3U", "M3U8", "XTREAM", "STALKER") || server.isBlank()) null
            else BrowserSubscription(type, server, item.optString("username"), item.optString("password"), item.optString("mac"), item.optString("name"))
        }
    }.getOrDefault(emptyList())
}

internal fun latestBrowserSubscription(context: Context): BrowserSubscription? {
    val prefs = context.getSharedPreferences("lili8k_subscriptions", Context.MODE_PRIVATE)
    val sources = allBrowserSubscriptions(context)
    val activeKey = prefs.getString("active_subscription_key", "").orEmpty()
    val activeServer = prefs.getString("active_server", "").orEmpty()
    return sources.lastOrNull { activeKey.isNotBlank() && it.key == activeKey }
        ?: sources.lastOrNull { it.server == activeServer } ?: sources.lastOrNull()
}

internal fun loadChannelsForSource(source: BrowserSubscription, section: String): List<M3uChannel> {
    val loaded = when (source.type.uppercase()) {
        "M3U", "M3U8" -> {
            val parsed = M3uImporter.downloadAndParse(source.server)
            when (section.uppercase()) {
                "REPLAY" -> emptyList()
                "FILMS" -> parsed.channels.filter { isFilm(it) }
                "SERIES" -> parsed.channels.filter { isSeries(it) }
                else -> parsed.channels.filterNot { isFilm(it) || isSeries(it) }
            }
        }
        "XTREAM" -> if (section.uppercase() == "REPLAY") XtreamImporter.loadReplayChannels(XtreamAccount(source.server, source.username, source.password))
            else XtreamImporter.load(XtreamAccount(source.server, source.username, source.password), section.uppercase())
        "STALKER" -> when (section.uppercase()) {
            "LIVE TV", "LIVE", "KIDS", "SPORT" -> StalkerImporter.loadChannels(StalkerAccount(source.server, source.mac))
            "FILMS" -> StalkerImporter.loadVodMovies(StalkerAccount(source.server, source.mac))
            "SERIES" -> StalkerImporter.loadSeries(StalkerAccount(source.server, source.mac))
            else -> emptyList()
        }
        else -> emptyList()
    }
    val filtered = when (section.uppercase()) {
        "KIDS" -> loaded.filter { isKidsContent(it) }
        "SPORT" -> loaded.filter { isSportContent(it) }
        else -> loaded
    }
    return source.tag(filtered)
}

internal suspend fun loadHomeCatalog(context: Context, section: String): List<M3uChannel> = withContext(Dispatchers.IO) {
    val blockAdult = context.getSharedPreferences("lili8k_parental", Context.MODE_PRIVATE).getBoolean("adult_block", false)
    allBrowserSubscriptions(context).flatMap { source -> runCatching { loadChannelsForSource(source, section) }.getOrDefault(emptyList()) }
        .distinctBy { browserChannelIdentity(it) }
        .let { filterHomeSection(it, section, blockAdult) }
}
internal fun filterHomeSection(
    channels: List<M3uChannel>,
    section: String,
    blockAdult: Boolean
): List<M3uChannel> {
    val safeCatalog = filterAdultContent(channels, blockAdult)
    return when (section.uppercase()) {
        "SPORT" -> safeCatalog.filter { isSportContent(it) }
        "KIDS" -> safeCatalog.filter { isKidsContent(it) }
        else -> safeCatalog
    }
}

internal fun isFilm(channel: M3uChannel): Boolean {
    val type = normalizeIptvLabel(channel.contentType.trim())
    if (type in listOf("movie", "movies", "film", "films", "vod", "video", "vod movie", "vod_movie")) return true
    if (type in listOf("series", "serie", "tv", "show", "episode", "series vod")) return false
    val label = normalizeIptvLabel(channel.group + " " + channel.name)
    if (listOf("movie", "movies", "film", "filmler", "sinema", "vod", "cinema", "أفلام", "افلام", "فيلم")
        .any { label.contains(normalizeIptvLabel(it)) }) return true
    val url = channel.streamUrl.lowercase()
    val extension = url.substringBefore('?').substringAfterLast('/').substringAfterLast('.', "")
    return url.contains("/movie/") || url.contains("/vod/") ||
        extension in setOf("mp4", "mkv", "avi", "mov", "m4v", "wmv")
}

private fun isSeries(channel: M3uChannel): Boolean {
    val type = channel.contentType.trim().lowercase()
    if (type in listOf("series", "serie", "tv show", "shows", "episode")) return true
    if (type in listOf("movie", "movies", "film", "films", "vod", "video")) return false
    val label = normalizeIptvLabel(channel.group + " " + channel.name)
    return listOf("series", "serie", "tv show", "saison", "season", "episode", "dizi", "diziler", "bolum", "sezon", "مسلسل", "مسلسلات", "موسم", "حلقة")
        .any { label.contains(normalizeIptvLabel(it)) }
}

internal fun filterAdultContent(channels: List<M3uChannel>, blockAdult: Boolean): List<M3uChannel> =
    // Compatibility wrapper: never remove adult entries from a playlist. The PIN gate protects playback.
    channels

internal fun isAdultContent(channel: M3uChannel): Boolean {
    // Filtrage basé sur les libellés fournis par la playlist uniquement.
    val label = (channel.name + " " + channel.group).lowercase()
        .replace('_', ' ')
        .replace('-', ' ')
    val markers = listOf(
        "adult", "adults", "adult channel", "adult only", "18+", "18 plus",
        "18 ans", "18 years", "xxx", "porn", "porno", "pornographic",
        "erotic", "erotique", "erotica", "hentai", "playboy", "blue movie",
        "uncensored", "mature content", "explicit content",
        "contenu adulte", "pour adultes", "réservé aux adultes",
        "interdit aux moins de 18", "déconseillé aux moins de 18",
        "للكبار", "للبالغين", "للكبار فقط", "للبالغين فقط",
        "ممنوع للاطفال", "ممنوع للأطفال", "افلام للكبار",
        "أفلام للكبار", "اباحي", "إباحي", "جنس", "سكس"
    )
    if (markers.any { marker -> label.contains(marker) }) return true
    return Regex("""(^|\s)(x{2,}|18\s*\+|xxx)(\s|$)""", RegexOption.IGNORE_CASE)
        .containsMatchIn(label)
}

 
internal fun isKidsContent(channel: M3uChannel): Boolean {
    val label = (channel.name + " " + channel.group).lowercase()
        .replace('_', ' ')
        .replace('-', ' ')
    return listOf(
        "kids", "kid", "children", "cartoon", "animation", "jeunesse", "enfant",
        "dessin animé", "dessins animés", "child", "junior", "disney junior",
        "أطفال", "اطفال", "للأطفال", "للاطفال", "طفل", "كرتون", "رسوم متحركة",
        "براعم", "طيور الجنة", "ماجد", "cocuk", "cocuklar", "cizgi film"
    ).any { label.contains(it) }
}

internal fun isSportContent(channel: M3uChannel): Boolean {
    val label = (channel.name + " " + channel.group).lowercase()
        .replace('_', ' ')
        .replace('-', ' ')
    return listOf(
        "sport", "sports", "football", "soccer", "tennis", "basket", "basketball",
        "rugby", "formula 1", "formula1", "f1", "motorsport", "cricket", "volleyball",
        "رياضة", "رياضية", "رياضي", "كرة القدم", "كرة السلة", "كرة اليد", "spor", "futbol", "basketbol",
        "كرة الطائرة", "تنس", "مصارعة", "سباق", "فورمولا"
    ).any { label.contains(it) }
}


internal fun playbackPositionStorageKey(streamKey: String): String =
    "position_v2_" + MessageDigest.getInstance("SHA-256")
        .digest(streamKey.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

private fun legacyPlaybackPositionStorageKey(streamKey: String): String =
    "position_${streamKey.hashCode()}"

private fun loadPlaybackPosition(context: Context, streamKey: String): Long {
    val prefs = context.getSharedPreferences("lili8k_playback_history", Context.MODE_PRIVATE)
    val key = playbackPositionStorageKey(streamKey)
    val saved = prefs.getLong(key, -1L)
    if (saved >= 0L) return saved
    val legacyKey = legacyPlaybackPositionStorageKey(streamKey)
    val legacyPosition = prefs.getLong(legacyKey, 0L)
    if (legacyPosition > 0L) {
        prefs.edit().putLong(key, legacyPosition).remove(legacyKey).apply()
    }
    return legacyPosition
}

private fun savePlaybackPosition(context: Context, streamKey: String, position: Long, duration: Long) {
    val prefs = context.getSharedPreferences("lili8k_playback_history", Context.MODE_PRIVATE)
    val key = playbackPositionStorageKey(streamKey)
    val legacyKey = legacyPlaybackPositionStorageKey(streamKey)
    val editor = prefs.edit().remove(legacyKey)
    if (duration > 0 && position >= duration - 10_000) {
        editor.remove(key).apply()
    } else {
        editor.putLong(key, position).apply()
    }
}

private fun clearPlaybackPosition(context: Context, streamKey: String) {
    val prefs = context.getSharedPreferences("lili8k_playback_history", Context.MODE_PRIVATE)
    prefs.edit()
        .remove(playbackPositionStorageKey(streamKey))
        .remove(legacyPlaybackPositionStorageKey(streamKey))
        .apply()
}


internal fun moveBrowserSelection(currentIndex: Int, delta: Int, itemCount: Int): Int {
    if (itemCount <= 0) return -1
    if (currentIndex !in 0 until itemCount) return if (delta < 0) itemCount - 1 else 0
    return (currentIndex + delta).coerceIn(0, itemCount - 1)
}
