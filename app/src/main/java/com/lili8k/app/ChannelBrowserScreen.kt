package com.lili8k.app

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import coil.compose.rememberAsyncImagePainter
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.security.MessageDigest

private val BrowserBg = Color(0xFF0B111B)
private val BrowserText = Color(0xFFF3F0FA)
private val BrowserAccent = Color(0xFF9A7BFF)

private fun sectionPhoto(section: String): String = when (section.uppercase()) {
    "LIVE TV", "TV LIVE", "LIVE" ->
        "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?auto=format&fit=crop&fm=jpg&q=90&w=2560"
    "FILMS", "FILM" ->
        "https://images.unsplash.com/photo-1478720568477-152d9b164e26?auto=format&fit=crop&fm=jpg&q=90&w=2560"
    "SERIES", "SERIE" ->
        "https://images.unsplash.com/photo-1485846234645-a62644f84728?auto=format&fit=crop&fm=jpg&q=90&w=2560"
    "KIDS" ->
        "https://images.unsplash.com/photo-1503454537195-1dcabb73ffb9?auto=format&fit=crop&fm=jpg&q=90&w=2560"
    "SPORT" ->
        "https://images.unsplash.com/photo-1431324155629-1a6deb1dec8d?auto=format&fit=crop&fm=jpg&q=90&w=2560"
    "REPLAY" ->
        "https://images.unsplash.com/photo-1522778119026-d647f0596c20?auto=format&fit=crop&fm=jpg&q=90&w=2560"
    else ->
        "https://images.unsplash.com/photo-1519608487953-e999c86e7455?auto=format&fit=crop&fm=jpg&q=90&w=2560"
}

private fun sectionBackground(section: String): List<Color> = when (section.uppercase()) {
    "LIVE TV", "LIVE" -> listOf(Color(0xFF0A2028), Color(0xFF1D5149), Color(0xFF0B111B))
    "FILMS" -> listOf(Color(0xFF21152E), Color(0xFF563B68), Color(0xFF0B111B))
    "SERIES" -> listOf(Color(0xFF17142B), Color(0xFF40346B), Color(0xFF0B111B))
    "KIDS" -> listOf(Color(0xFF102A25), Color(0xFF28604D), Color(0xFF0B111B))
    "SPORT" -> listOf(Color(0xFF142A20), Color(0xFF3B6240), Color(0xFF0B111B))
    "REPLAY" -> listOf(Color(0xFF241B2A), Color(0xFF57435E), Color(0xFF0B111B))
    else -> listOf(BrowserBg, Color(0xFF17132F), BrowserBg)
}

@Composable
fun ChannelBrowserScreen(section: String, onBack: () -> Unit, platformBrand: String? = null, initialQuery: String = "") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var channels by remember { mutableStateOf<List<M3uChannel>>(emptyList()) }
    var parentChannels by remember { mutableStateOf<List<M3uChannel>?>(null) }
    var selectedIndex by remember { mutableIntStateOf(-1) }
    var remoteSelectionIndex by remember { mutableIntStateOf(0) }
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
    var playbackDiagnostic by remember { mutableStateOf<SmartDiagnostic?>(null) }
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
    val savedBrowserSources = remember(context) { allBrowserSubscriptions(context) }
    var selectedSubscriptionKey by remember { mutableStateOf("ALL") }
    val showSubscriptionRail = savedBrowserSources.size > 1 && section.uppercase() in listOf("LIVE TV", "LIVE")
    val subscriptionOptions = remember(savedBrowserSources) {
        listOf("ALL" to "TOUS LES ABONNEMENTS") + savedBrowserSources.map { source ->
            source.key to source.name.ifBlank {
                source.type + " · " + source.server.substringAfterLast('/').ifBlank { source.server }
            }
        }
    }
    var remoteSubscriptionIndex by remember { mutableIntStateOf(0) }
    var subscriptionFocusMode by remember { mutableStateOf(showSubscriptionRail) }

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

    LaunchedEffect(section, platformBrand, selectedSubscriptionKey, initialQuery) {
        loading = true
        channels = emptyList()
        parentChannels = null
        platformCatalogFallback = false
        selectedIndex = -1
        selectedGroup = null
        query = initialQuery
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
                // Network access and all large-list merging/filtering run off the UI thread.
                // This prevents Compose from freezing while providers return very large catalogues.
                val processed = withContext(Dispatchers.IO) {
                    // Keep only the final catalogue in memory. Retaining every source Result
                    // while also building merged/filtered copies doubled or tripled peak RAM
                    // on large IPTV playlists and could crash lower-memory Android devices.
                    val unique = LinkedHashMap<String, M3uChannel>()
                    var failedSources = 0
                    var firstFailure = ""
                    val blockAdult = context.getSharedPreferences("lili8k_parental", Context.MODE_PRIVATE)
                        .getBoolean("adult_block", false)
                    for (source in sources) {
                        try {
                            val sourceChannels = loadChannelsForSource(source, section)
                            for (channel in sourceChannels) {
                                if (platformBrand != null && !isPlatformCatalogMatch(channel, platformBrand)) continue
                                if (blockAdult && isAdultContent(channel)) continue
                                unique.putIfAbsent(browserChannelIdentity(channel), channel)
                            }
                        } catch (error: Exception) {
                            failedSources++
                            if (firstFailure.isBlank()) firstFailure = error.message ?: "erreur inconnue"
                        }
                    }
                    Triple(unique.values.toList(), failedSources, firstFailure)
                }
                channels = processed.first
                if (platformBrand != null) platformCatalogFallback = false
                val failedSources = processed.second
                val firstFailure = processed.third
                status = when {
                    channels.isEmpty() && platformBrand != null -> "Aucun contenu identifié pour $platformBrand dans votre abonnement."
                    channels.isEmpty() && section == "REPLAY" && sources.none { it.type == "XTREAM" } -> "Le Replay nécessite un abonnement Xtream compatible."
                    channels.isEmpty() && section == "REPLAY" -> "Aucune chaîne avec Replay activé sur les abonnements sélectionnés."
                    channels.isEmpty() && failedSources == sources.size -> "Impossible de charger les abonnements sélectionnés : " + firstFailure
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
                val detail = "${error.errorCodeName} ${error.message.orEmpty()}"
                val httpCode = Regex("\\b(401|403|404|408|425|429|500|502|503|504)\\b").find(detail)?.value?.toIntOrNull()
                playbackDiagnostic = LiliSmartEngine.diagnoseNetworkError(httpCode, detail)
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
        playbackError = ""
        playbackDiagnostic = null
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

    val groups = remember(channels) { channels.map { it.group }.filter { it.isNotBlank() }.distinct().sorted() }
    val visibleChannels = remember(channels, query, favorites, showFavorites, selectedGroup, sortAlphabetically) {
        val filtered = channels.filter { channel ->
            (selectedGroup == null || channel.group == selectedGroup) &&
                (!showFavorites || favorites.contains(favoriteKey(channel.streamUrl))) &&
                (query.isBlank() || channel.name.contains(query, ignoreCase = true) || channel.group.contains(query, ignoreCase = true))
        }
        if (sortAlphabetically) filtered.sortedBy { it.name.lowercase() } else filtered
    }

    LaunchedEffect(channels, query, favorites, showFavorites, selectedGroup, sortAlphabetically) {
        remoteSelectionIndex = 0
    }

    val motion = androidx.compose.animation.core.rememberInfiniteTransition(label = "lili-tv-motion")
    val wave by motion.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(18000, easing = androidx.compose.animation.core.LinearEasing)
        ), label = "lili-tv-wave"
    )
    val focusGlowAngle by motion.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(2200, easing = androidx.compose.animation.core.LinearEasing)
        ), label = "lili-gold-focus-rotation"
    )
    val baseColors = sectionBackground(section)
    val animatedColors = listOf(
        androidx.compose.ui.graphics.lerp(baseColors[0], Color(0xFF174A72), wave),
        androidx.compose.ui.graphics.lerp(baseColors[1], Color(0xFF283B78), 1f - wave),
        androidx.compose.ui.graphics.lerp(baseColors[2], Color(0xFF0A3550), wave)
    )
    Column(
        Modifier.fillMaxSize()
            .paint(
                painter = rememberAsyncImagePainter(model = sectionPhoto(section)),
                contentScale = ContentScale.Crop
            )
            .background(Brush.verticalGradient(
                colors = listOf(
                    Color(0xC9081428),
                    Color(0xA9081A32),
                    Color(0xE6081020)
                )
            ))
            .padding(16.dp)
            .focusRequester(browserFocusRequester)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionDown -> {
                        if (showSubscriptionRail && subscriptionFocusMode) {
                            remoteSubscriptionIndex = moveBrowserSelection(remoteSubscriptionIndex, 1, subscriptionOptions.size)
                        } else {
                            remoteSelectionIndex = moveBrowserSelection(remoteSelectionIndex, 1, visibleChannels.size)
                        }
                        true
                    }
                    Key.DirectionUp -> {
                        if (showSubscriptionRail && subscriptionFocusMode) {
                            remoteSubscriptionIndex = moveBrowserSelection(remoteSubscriptionIndex, -1, subscriptionOptions.size)
                        } else {
                            remoteSelectionIndex = moveBrowserSelection(remoteSelectionIndex, -1, visibleChannels.size)
                        }
                        true
                    }
                    Key.DirectionRight -> {
                        if (showSubscriptionRail && subscriptionFocusMode) {
                            subscriptionFocusMode = false
                            true
                        } else false
                    }
                    Key.DirectionLeft -> {
                        if (showSubscriptionRail && !subscriptionFocusMode) {
                            subscriptionFocusMode = true
                            true
                        } else false
                    }
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                        if (showSubscriptionRail && subscriptionFocusMode) {
                            val target = remoteSubscriptionIndex.coerceIn(0, subscriptionOptions.lastIndex)
                            selectedSubscriptionKey = subscriptionOptions[target].first
                            subscriptionFocusMode = false
                            remoteSelectionIndex = 0
                        } else if (visibleChannels.isNotEmpty()) {
                            val target = remoteSelectionIndex.coerceIn(0, visibleChannels.lastIndex)
                            val item = visibleChannels[target]
                            val absoluteIndex = channels.indexOfFirst { it.streamUrl == item.streamUrl }
                            if (absoluteIndex >= 0) playChannelAt(absoluteIndex)
                        }
                        true
                    }
                    Key.Back, Key.Escape -> {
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
                        true
                    }
                    else -> false
                }
            }
            .focusable()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape)
                        .background(Color(0x553A5360))
                        .border(1.dp, Color(0x6688BFB0), CircleShape)
                        .clickable { onBack() },
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) { Text("‹", color = BrowserText, fontSize = 30.sp) }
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
                modifier = Modifier.clickable {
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
            ) { Text("⛶", color = BrowserAccent, fontSize = 22.sp) }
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
                            ) { Text("×", color = BrowserAccent, fontSize = 25.sp) }
                            Row(
                            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                                .padding(bottom = 22.dp)
                                .background(Color(0xAA10141C), RoundedCornerShape(28.dp))
                                .border(1.dp, BrowserAccent.copy(alpha = .55f), RoundedCornerShape(28.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { if (selectedIndex > 0) playChannelAt(selectedIndex - 1) },
                                enabled = selectedIndex > 0
                                ) { Text("‹ PRÉCÉDENT", color = if (selectedIndex > 0) BrowserText else BrowserText.copy(alpha = .35f), fontSize = 12.sp) }
                                IconButton(
                                    onClick = { if (selectedIndex < channels.lastIndex) playChannelAt(selectedIndex + 1) },
                                    enabled = selectedIndex < channels.lastIndex
                                ) { Text("SUIVANT ›", color = if (selectedIndex < channels.lastIndex) BrowserAccent else BrowserText.copy(alpha = .35f), fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }
            Text(channels[selectedIndex].name, color = BrowserText, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
            if (playbackError.isNotBlank()) {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text(playbackError, color = Color(0xFFFFC4C4), fontSize = 12.sp)
                    playbackDiagnostic?.let { diagnostic ->
                        Text(diagnostic.title, color = BrowserAccent, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Text(diagnostic.explanation, color = BrowserText.copy(alpha = .82f), fontSize = 11.sp)
                        Text(diagnostic.suggestedAction, color = BrowserText.copy(alpha = .72f), fontSize = 11.sp)
                    }
                    TextButton(onClick = {
                        if (lastStreamUrl.isNotBlank()) playSelectedStream(lastStreamUrl, lastHistoryKey)
                    }) { Text("RÉESSAYER LA LECTURE", color = BrowserAccent) }
                }
            }
            if (section in listOf("FILMS", "SERIES")) {
                TextButton(onClick = {
                    channels.getOrNull(selectedIndex)?.let { item ->
                        clearPlaybackPosition(context, item.streamUrl)
                        player.seekTo(0)
                        status = "Lecture reprise depuis le début."
                    }
                }) { Text("RECOMMENCER DEPUIS LE DÉBUT", color = BrowserAccent) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                IconButton(                    onClick = { if (selectedIndex > 0) playChannelAt(selectedIndex - 1) },
                    enabled = selectedIndex > 0,
                    modifier = Modifier.size(44.dp).background(Color(0x553A5360), CircleShape)
                        .border(1.dp, Color(0x6688BFB0), CircleShape)
                ) { Text("‹", color = BrowserText, fontSize = 28.sp) }
                IconButton(
                    onClick = { if (selectedIndex < channels.lastIndex) playChannelAt(selectedIndex + 1) },
                    enabled = selectedIndex < channels.lastIndex,
                    modifier = Modifier.size(44.dp).background(Color(0x553A5360), CircleShape)
                        .border(1.dp, Color(0x6688BFB0), CircleShape)
                ) { Text("›", color = BrowserText, fontSize = 28.sp) }
                IconButton(
                    onClick = { player.pause(); selectedIndex = -1; epgPrograms = emptyList() },
                    modifier = Modifier.size(44.dp).background(Color(0x553A5360), CircleShape)
                        .border(1.dp, BrowserAccent.copy(alpha = .75f), CircleShape)
                ) { Text("×", color = BrowserAccent, fontSize = 24.sp) }
            }
            if (section in listOf("LIVE TV", "LIVE")) {
                TextButton(onClick = {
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
        if (showSubscriptionRail) {
            Text(
                "ABONNEMENTS · ${subscriptionOptions.size}",
                color = BrowserText.copy(alpha = .72f),
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 116.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(subscriptionOptions, key = { it.first }) { option ->
                    val isSelected = selectedSubscriptionKey == option.first
                    val optionIndex = subscriptionOptions.indexOf(option)
                    val isFocused = subscriptionFocusMode && remoteSubscriptionIndex == optionIndex
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .drawBehind {
                                if (isFocused) {
                                    rotate(focusGlowAngle) {
                                        drawRoundRect(
                                            brush = Brush.sweepGradient(
                                                listOf(Color.Transparent, Color(0x22FFD76A), Color(0xFFFFD76A), Color(0xFFFFF1B8), Color.Transparent)
                                            ),
                                            style = Stroke(width = 4.dp.toPx())
                                        )
                                    }
                                }
                            }
                            .background(
                                when {
                                    isFocused -> Color(0x55D9B45B)
                                    isSelected -> Color(0x554B9FFF)
                                    else -> Color(0x22101828)
                                },
                                RoundedCornerShape(12.dp)
                            )
                            .then(
                                when {
                                    isFocused -> Modifier.border(1.5.dp, Color(0xFFFFD76A), RoundedCornerShape(12.dp))
                                    isSelected -> Modifier.border(1.dp, Color(0xFF72B8FF), RoundedCornerShape(12.dp))
                                    else -> Modifier.border(1.dp, Color(0x227F9AB8), RoundedCornerShape(12.dp))
                                }
                            )
                            .clickable {
                                selectedSubscriptionKey = option.first
                                remoteSubscriptionIndex = optionIndex
                                subscriptionFocusMode = false
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(
                            if (isSelected) "●" else "○",
                            color = if (isSelected) BrowserAccent else BrowserText.copy(alpha = .55f),
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(option.second, color = BrowserText, fontSize = 12.sp, maxLines = 1)
                        Spacer(Modifier.weight(1f))
                        if (isFocused) Text("OK", color = Color(0xFFFFD76A), fontSize = 9.sp)
                    }
                }
            }
            Text(
                if (subscriptionFocusMode) "↑ ↓ اختيار الاشتراك · OK تأكيد · → القنوات"
                else "← الرجوع إلى قائمة الاشتراكات",
                color = BrowserText.copy(alpha = .48f),
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 3.dp, bottom = 3.dp)
            )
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
                TextButton(onClick = {
                    query = ""
                    selectedGroup = null
                    showFavorites = false
                    sortAlphabetically = false
                }) {
                    Text("EFFACER LES FILTRES", color = BrowserAccent)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(visibleChannels) { channel ->
                    val isPosterSection = section.uppercase() in listOf("FILMS", "SERIES")
                    val isRemoteFocused = channel.streamUrl == visibleChannels.getOrNull(remoteSelectionIndex)?.streamUrl
                    val isPlaying = channel.streamUrl == channels.getOrNull(selectedIndex)?.streamUrl
                    Row(
                        Modifier.fillMaxWidth()
                            .drawBehind {
                                if (isRemoteFocused) {
                                    rotate(focusGlowAngle) {
                                        drawRoundRect(
                                            brush = Brush.sweepGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color(0x22FFD76A),
                                                    Color(0xFFFFD76A),
                                                    Color(0xFFFFF1B8),
                                                    Color(0x22FFD76A),
                                                    Color.Transparent
                                                )
                                            ),
                                            style = Stroke(width = 4.dp.toPx())
                                        )
                                    }
                                    drawRoundRect(
                                        color = Color(0x66FFD76A),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                            }
                            .background(
                                when {
                                    isPlaying -> Color(0x664B9FFF)
                                    isRemoteFocused -> Color(0x55D9B45B)
                                    else -> Color.Transparent
                                },
                                CircleShape
                            )
                            .then(
                                when {
                                    isPlaying -> Modifier.border(1.5.dp, Color(0xFF72B8FF), CircleShape)
                                    isRemoteFocused -> Modifier.border(1.dp, Color(0x99FFD76A), CircleShape)
                                    else -> Modifier
                                }
                            )
                            .clickable {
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
                                                val blockAdult = context.getSharedPreferences("lili8k_parental", Context.MODE_PRIVATE)
                                                    .getBoolean("adult_block", false)
                                                channels = filterAdultContent(source.tag(episodes), blockAdult)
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
                            }.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                        if (isPosterSection) Modifier.size(width = 72.dp, height = 104.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                        else Modifier.size(62.dp).clip(CircleShape)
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
                            Text(channel.name, color = BrowserText, fontSize = 14.sp, maxLines = 1)
                            if (!isPosterSection && channel.group.isNotBlank()) Text(channel.group, color = BrowserText.copy(alpha = .58f), fontSize = 10.sp, maxLines = 1)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val key = favoriteKey(channel.streamUrl)
                            Text(
                                if (favorites.contains(key)) "★" else "☆",
                                color = BrowserAccent,
                                modifier = Modifier.clickable {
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


/**
 * Shared lightweight home catalogue loader. It reuses the same subscription adapters
 * as the browser so the home screen and LILI AI never invent a separate parsing path.
 */
internal fun loadHomeCatalog(context: Context, section: String): List<M3uChannel> {
    val sources = allBrowserSubscriptions(context)
    if (sources.isEmpty()) return emptyList()
    val active = latestBrowserSubscription(context)
    val ordered = if (active == null) sources else sources.filter { it.key != active.key } + active
    return ordered.asReversed().flatMap { source ->
        runCatching { loadChannelsForSource(source, section) }.getOrDefault(emptyList())
    }.distinctBy { browserChannelIdentity(it) }
}

// Restored shared catalog filters, playback resume storage, and remote selection helpers.
private fun isFilm(channel: M3uChannel): Boolean {
    val type = channel.contentType.trim().lowercase()
    if (type in listOf("movie", "movies", "film", "films", "vod", "video")) return true
    if (type in listOf("series", "serie", "tv", "show", "episode")) return false
    return (channel.group + " " + channel.name).contains(
        Regex("movie|movies|film|vod|cinéma|cinema|أفلام|افلام|فيلم", RegexOption.IGNORE_CASE)
    )
}

private fun isSeries(channel: M3uChannel): Boolean {
    val type = channel.contentType.trim().lowercase()
    if (type in listOf("series", "serie", "tv show", "shows", "episode")) return true
    if (type in listOf("movie", "movies", "film", "films", "vod", "video")) return false
    return (channel.group + " " + channel.name).contains(
        Regex("series|serie|tv show|saison|season|episode|مسلسل|مسلسلات|موسم|حلقة", RegexOption.IGNORE_CASE)
    )
}

internal fun filterAdultContent(channels: List<M3uChannel>, blockAdult: Boolean): List<M3uChannel> =
    if (blockAdult) channels.filterNot { isAdultContent(it) } else channels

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
        "براعم", "طيور الجنة", "ماجد"
    ).any { label.contains(it) }
}

internal fun isSportContent(channel: M3uChannel): Boolean {
    val label = (channel.name + " " + channel.group).lowercase()
        .replace('_', ' ')
        .replace('-', ' ')
    return listOf(
        "sport", "sports", "football", "soccer", "tennis", "basket", "basketball",
        "rugby", "formula 1", "formula1", "f1", "motorsport", "cricket", "volleyball",
        "رياضة", "رياضية", "رياضي", "كرة القدم", "كرة السلة", "كرة اليد",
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

/** Applies the same category and parental-control rules to home screen rows. */
internal fun filterHomeSection(
    channels: List<M3uChannel>,
    section: String,
    blockAdult: Boolean
): List<M3uChannel> {
    val categoryFiltered = when (section.trim().uppercase()) {
        "SPORT", "SPORTS" -> channels.filter { isSportContent(it) }
        "KIDS", "CHILDREN" -> channels.filter { isKidsContent(it) }
        else -> channels
    }
    return filterAdultContent(categoryFiltered, blockAdult)
}
