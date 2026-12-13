package com.lili8k.app

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.focusable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Night = Color(0xFF07101F)
private val RoyalBlue = Color(0xFF2864D8)
private val BlueGlow = Color(0xFF4B8DFF)
private val Silver = Color(0xFFC7D0DC)
private val SoftWhite = Color(0xFFF1F5FA)

private data class LiliUpdateInfo(val version: String, val downloadUrl: String)

class MainActivity : ComponentActivity() {
    @Volatile
    var lastUserInteractionMillis: Long = android.os.SystemClock.uptimeMillis()
        private set

    fun markUserInteraction() {
        lastUserInteractionMillis = android.os.SystemClock.uptimeMillis()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        markUserInteraction()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(color = Night) { LiliHome() }
            }
        }
    }
}

@Composable
private fun LiliHome() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sections = listOf("HOME", "LIVE TV", "FILMS", "SERIES", "KIDS", "SPORT", "REPLAY")
    var navigationStack by remember { mutableStateOf(listOf(LILI_HOME_ROUTE)) }
    val selected = navigationStack.last()
    var selectedPlatform by remember { mutableStateOf<String?>(null) }
    val navigateTo: (String) -> Unit = { destination ->
        navigationStack = pushAppRoute(navigationStack, destination)
    }
    val goBack: () -> Unit = {
        if (selectedPlatform != null) selectedPlatform = null
        else navigationStack = popAppRoute(navigationStack)
    }
    var intro by remember { mutableStateOf(true) }
    BackHandler(enabled = !intro) { goBack() }
    var currentTime by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    var networkConnected by remember { mutableStateOf(isNetworkConnected(context)) }
    var updateInfo by remember { mutableStateOf<LiliUpdateInfo?>(null) }
    var playbackActive by remember { mutableStateOf(false) }
    var screensaverActive by remember { mutableStateOf(false) }
    var screensaverBackgroundIndex by remember { mutableIntStateOf(0) }
    val hostActivity = context as? MainActivity
    LaunchedEffect(hostActivity, intro, playbackActive) {
        while (true) {
            screensaverActive = shouldShowLiliScreensaver(
                intro = intro,
                playbackActive = playbackActive,
                idleMillis = if (hostActivity == null) 0L
                    else android.os.SystemClock.uptimeMillis() - hostActivity.lastUserInteractionMillis
            )
            delay(500L)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            networkConnected = isNetworkConnected(context)
            delay(10_000)
        }
    }
    LaunchedEffect(Unit) {
        // Keep the update dialog off the 7-second intro animation.
        delay(7_500)
        updateInfo = withContext(Dispatchers.IO) { fetchLatestLiliUpdate(BuildConfig.VERSION_NAME) }
    }
    var backgroundImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var screensaverImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var backgroundIndex by remember { mutableIntStateOf(0) }
    val backgrounds = remember { lili8kBackgroundPalettes() }
    LaunchedEffect(screensaverActive, screensaverImages) {
        if (!screensaverActive || screensaverImages.isEmpty()) return@LaunchedEffect
        // Screensaver has its own catalogue and index; it never follows the Home selection.
        screensaverBackgroundIndex = 0
        while (true) {
            delay(30_000L)
            screensaverBackgroundIndex = (screensaverBackgroundIndex + 1) % screensaverImages.size
        }
    }
    LaunchedEffect(Unit) {
        // Home and screensaver load independently from IPTV logos and episode artwork.
        backgroundImages = withContext(Dispatchers.IO) { lili8kHomeBackgroundImages() }
        screensaverImages = withContext(Dispatchers.IO) { lili8kScreensaverBackgroundImages() }
        val savedIndex = context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
            .getInt("background_index", 0)
        backgroundIndex = if (backgroundImages.isEmpty()) 0 else savedIndex.mod(backgroundImages.size)
    }
    LaunchedEffect(Unit) {
        delay(7000)
        intro = false
    }
    LaunchedEffect(backgroundImages) {
        if (backgroundImages.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(60_000)
            val nextIndex = (backgroundIndex + 1) % backgroundImages.size
            backgroundIndex = nextIndex
            context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
                .edit().putInt("background_index", nextIndex).apply()
        }
    }
    LaunchedEffect(selected, backgroundImages) {
        if (selected == "HOME" && backgroundImages.isNotEmpty()) {
            backgroundIndex = context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
                .getInt("background_index", backgroundIndex).mod(backgroundImages.size)
        }
    }

    updateInfo?.let { update ->
        AlertDialog(
            onDismissRequest = { updateInfo = null },
            title = { Text("Nouvelle mise à jour disponible") },
            text = { Text("LILI8K ${update.version} est disponible. Téléchargez le fichier APK puis confirmez son installation dans Android. Vos abonnements et paramètres sont conservés lors d'une mise à jour compatible.") },
            confirmButton = {
                TextButton( modifier = Modifier.tvRemoteFocus("HOME"),onClick = {
                    updateInfo = null
                    downloadLiliUpdate(context, update.downloadUrl, update.version)
                }) { Text("TÉLÉCHARGER") }
            },
            dismissButton = { TextButton( modifier = Modifier.tvRemoteFocus("HOME"),onClick = { updateInfo = null }) { Text("PLUS TARD") } }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize()
            .background(Brush.linearGradient(backgrounds[backgroundIndex % backgrounds.size]))
    ) {
        backgroundImages.getOrNull(backgroundIndex)?.let { artworkUrl ->
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.94f)
            )
        }
        if (intro) {
            IntroCinemaScreen()
        } else if (selectedPlatform != null) {
            ChannelBrowserScreen(section = "FILMS", onBack = { selectedPlatform = null }, platformBrand = selectedPlatform, onPlaybackStateChanged = {
                    playbackActive = it
                    if (it) screensaverActive = false
                    else hostActivity?.markUserInteraction()
                })
        } else if (selected == "JEUX") {
            GamesScreen(onBack = goBack)
        } else if (selected == "SEARCH") {
            SmartSearchScreen(onBack = goBack)
        } else if (selected == "AI CINEMA") {
            AiCinemaScreen(onBack = goBack)
        } else if (selected in listOf("CULTURE", "PLANÈTE", "LIVRES", "MUSIQUE", "ACTUS", "FAMILLE")) {
            val hubTab = when (selected) {
                "PLANÈTE" -> "PLANÈTE"
                "LIVRES" -> "LIVRES"
                "MUSIQUE" -> "MUSIQUE"
                "ACTUS" -> "ACTUALITÉS"
                "FAMILLE" -> "ENFANTS"
                else -> "CULTURE"
            }
            EntertainmentHubScreen(onBack = goBack, initialTab = hubTab)
        } else if (selected == "CHAÎNES OUVERTES") {
            WorldDiscoveryScreen(onBack = goBack, initialTab = "CHAÎNES")
        } else if (selected == "CINÉMA" || selected == "WORLD") {
            WorldDiscoveryScreen(onBack = goBack)
        } else if (selected == "DOCS") {
            DocumentaryScreen(onBack = goBack)
        } else if (selected == "ISLAM") {
            IslamicCenterScreen(onBack = goBack)
        } else if (selected == "SETTINGS") {
            SubscriptionScreen(onBack = goBack)
        } else if (selected == "SPORT") {
            SportCenterScreen(
                onBack = goBack,
                onOpenSportDocs = { navigateTo("DOCUMENTAIRES SPORT") },
                onOpenSportChannels = { navigateTo("SPORT LIVE") }
            )
        } else if (selected == "SPORT LIVE") {
            ChannelBrowserScreen(section = "SPORT", onBack = goBack, onPlaybackStateChanged = {
                    playbackActive = it
                    if (!it) hostActivity?.markUserInteraction()
                })
        } else if (selected == "DOCUMENTAIRES" || selected == "DOCUMENTAIRES SPORT") {
            DocumentaryScreen(
                onBack = goBack,
                sportOnly = selected == "DOCUMENTAIRES SPORT"
            )
        } else if (selected in listOf("LIVE TV", "FILMS", "SERIES", "KIDS", "REPLAY")) {
            ChannelBrowserScreen(section = selected, onBack = goBack, onPlaybackStateChanged = {
                    playbackActive = it
                    if (!it) hostActivity?.markUserInteraction()
                })
        } else {
            LiliCinemaHome(
                currentTime = currentTime,
                networkConnected = networkConnected,
                onSelectSection = navigateTo,
                onSelectPlatform = { selectedPlatform = it }
            )
        }
        if (screensaverActive) {
            Box(
                modifier = Modifier.fillMaxSize()
                    .clickable { /* Activity.onUserInteraction resets the idle timer. */ }
            ) {
                screensaverImages.getOrNull(screensaverBackgroundIndex)?.let { saverImage ->
                    AsyncImage(
                        model = saverImage,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(1f)
                    )
                }
                Box(
                    modifier = Modifier.fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x22000000), Color.Transparent, Color(0x44000000))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentTime,
                            color = Color.White,
                            fontSize = 76.sp,
                            fontWeight = FontWeight.Light
                        )
                        Text(
                            text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
                                .replaceFirstChar { it.uppercase(Locale.getDefault()) },
                            color = Color(0xFFE4E7EC),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiliTopNavItem(
    label: String,
    section: String,
    onSelectSection: (String) -> Unit,
    initialFocus: Boolean = false
) {
    var focused by remember(section) { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(initialFocus) {
        if (initialFocus) focusRequester.requestFocus()
    }
    Text(
        text = label,
        color = if (focused) Color(0xFFFFD36A) else SoftWhite,
        fontSize = 13.sp,
        fontWeight = if (focused) FontWeight.ExtraBold else FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier.focusRequester(focusRequester).clip(CircleShape)
            .background(if (focused) Color(0x66B8860B) else Color.Transparent)
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) Color(0xFFFFD36A) else Color.Transparent,
                shape = CircleShape
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .tvRemoteFocus(section).clickable { onSelectSection(section) }
            .padding(horizontal = 11.dp, vertical = 11.dp)
    )
}

@Composable
private fun LiliCinemaHome(
    currentTime: String,
    networkConnected: Boolean,
    onSelectSection: (String) -> Unit,
    onSelectPlatform: (String) -> Unit
) {
    var showSections by remember { mutableStateOf(false) }
    BackHandler(enabled = showSections) { showSections = false }
    var menuFocused by remember { mutableStateOf(false) }
    var settingsFocused by remember { mutableStateOf(false) }
    val platforms = listOf("NETFLIX", "PRIME VIDEO", "DISNEY+", "MAX", "APPLE TV", "PARAMOUNT+", "HULU", "PEACOCK", "CRUNCHYROLL", "YOUTUBE", "OSN+", "CANAL+", "TUBI", "PLUTO TV", "PLEX", "RAKUTEN TV", "STREMIO", "ROKU")
    val sections = listOf(
        "REPLAY" to "Replay & programmes récents", "DOCS" to "Documentaires",
        "CULTURE" to "Culture & connaissances", "PLANÈTE" to "Planète, espace & nature", "LIVRES" to "Livres & bibliothèque",
        "MUSIQUE" to "Musique & podcasts", "ACTUS" to "Actualités",
        "JEUX" to "Jeux & quiz", "ISLAM" to "Espace islamique",
        "SEARCH" to "Recherche intelligente", "AI CINEMA" to "AI CINEMA — اقتراحات ذكية", "SETTINGS" to "Réglages & abonnements"
    )
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Color(0xB807101F), 0.48f to Color(0x3307101F), 1f to Color(0xA807101F)
        )))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color(0x6607101F), 0.48f to Color.Transparent, 1f to Color(0xD907101F)
        )))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 34.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0x55202B3E))
                    .border(1.dp, Color(0x33E8C779), RoundedCornerShape(22.dp))
                    .padding(horizontal = 15.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(painter = painterResource(id = R.drawable.lili8k_logo_mark),
                    contentDescription = "LILI8K", modifier = Modifier.size(46.dp))
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Text("LILI 8K", color = Color(0xFFF0D08A), fontSize = 19.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.8.sp, maxLines = 1)
                    Text("C I N E M A", color = Color(0xFFD6B36A), fontSize = 6.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, maxLines = 1)
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LiliTopNavItem("LIVE TV", "LIVE TV", onSelectSection, initialFocus = true)
                    LiliTopNavItem("FILMS", "FILMS", onSelectSection)
                    LiliTopNavItem("SÉRIES", "SERIES", onSelectSection)
                    LiliTopNavItem("KIDS", "KIDS", onSelectSection)
                    LiliTopNavItem("SPORT", "SPORT", onSelectSection)
                    LiliTopNavItem("ISLAM", "ISLAM", onSelectSection)
                }
                Icon(Icons.Filled.Wifi, contentDescription = "Wi-Fi",
                    tint = if (networkConnected) Color(0xFF63D6A2) else Silver.copy(alpha = .65f),
                    modifier = Modifier.size(16.dp))
                Text(currentTime, color = SoftWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Box(Modifier.size(38.dp).clip(CircleShape)
                    .background(if (menuFocused) Color(0x66B8860B) else Color(0x66202D45))
                    .border(if (menuFocused) 3.dp else 1.dp,
                        if (menuFocused) Color(0xFFFFD36A) else SoftWhite.copy(alpha = .25f), CircleShape)
                    .onFocusChanged { menuFocused = it.isFocused }.focusable().tvRemoteFocus("HOME").clickable { showSections = !showSections }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Menu, contentDescription = "Toutes les rubriques",
                        tint = SoftWhite, modifier = Modifier.size(18.dp))
                }
                Box(Modifier.size(38.dp).clip(CircleShape)
                    .background(if (settingsFocused) Color(0x66B8860B) else Color(0x66202D45))
                    .border(if (settingsFocused) 3.dp else 1.dp,
                        if (settingsFocused) Color(0xFFFFD36A) else SoftWhite.copy(alpha = .25f), CircleShape)
                    .onFocusChanged { settingsFocused = it.isFocused }.focusable().tvRemoteFocus("HOME").clickable { onSelectSection("SETTINGS") }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Settings, contentDescription = "Réglages",
                        tint = SoftWhite, modifier = Modifier.size(17.dp))
                }
            }
            HomeMovieFeed(platforms = platforms,
                onSelectPlatform = onSelectPlatform, onSelectSection = onSelectSection)
        }
        if (showSections) {
            Box(Modifier.fillMaxSize().background(Color(0xAA050B16)).clickable { showSections = false })
            Column(Modifier.align(Alignment.TopEnd).fillMaxHeight().widthIn(min = 270.dp, max = 390.dp)
                .background(Color(0xF20C1729), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .border(1.dp, Color(0x664B8DFF), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("TOUTES LES RUBRIQUES", color = SoftWhite, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.weight(1f))
                    Text("←", color = Silver, fontSize = 20.sp,
                        modifier = Modifier.tvRemoteFocus("HOME").clickable { showSections = false }.padding(5.dp))
                }
                sections.forEach { (key, label) ->
                    var focused by remember(key) { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().clip(CircleShape)
                        .background(if (focused) Color(0x55B8860B) else Color(0x442D4568))
                        .border(if (focused) 2.dp else 1.dp,
                            if (focused) Color(0xFFFFD36A) else Color.Transparent, CircleShape)
                        .onFocusChanged { focused = it.isFocused }.focusable().tvRemoteFocus("HOME").clickable {
                            showSections = false
                            onSelectSection(key)
                        }.padding(horizontal = 13.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = SoftWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.weight(1f))
                        Text("›", color = BlueGlow, fontSize = 20.sp)
                    }
                }
            }
        }
    }
}

private fun streamingLogoUrl(name: String): String {
    val slug = when (name) {
        "NETFLIX" -> "netflix"
        "PRIME VIDEO" -> "primevideo"
        "DISNEY+" -> "disneyplus"
        "MAX" -> "max"
        "APPLE TV" -> "appletv"
        "PARAMOUNT+" -> "paramountplus"
        "HULU" -> "hulu"
        "PEACOCK" -> "peacock"
        "CRUNCHYROLL" -> "crunchyroll"
        "YOUTUBE" -> "youtube"
        "TUBI" -> "tubi"
        "PLUTO TV" -> "plutotv"
        "PLEX" -> "plex"
        "RAKUTEN TV" -> "rakutentv"
        "STREMIO" -> "stremio"
        "ROKU" -> "roku"
        "OSN+" -> return "https://commons.wikimedia.org/wiki/Special:FilePath/OSN%2B_logo.svg"
        "CANAL+" -> return "https://thumb.canalplus.pro/http/unsafe/%7BresolutionXY%7D/filters%3Aquality%28%7BimageQualityPercentage%7D%29/canalplus-cdn.canal-plus.io/p1/channel/40052/canal-ouah/CHN43FN/CHN43FN_301_29082023"
        else -> return ""
    }
    val color = when (name) {
        "NETFLIX" -> "E50914"
        "PRIME VIDEO" -> "39A8FF"
        "DISNEY+" -> "65AFFF"
        "MAX" -> "8CB7FF"
        "APPLE TV" -> "F1F5FA"
        "PARAMOUNT+" -> "42A5F5"
        "HULU" -> "1CE783"
        "PEACOCK" -> "FFB44A"
        "CRUNCHYROLL" -> "FF8A24"
        "TUBI" -> "FFFFFF"
        "PLUTO TV" -> "FFFFFF"
        "PLEX" -> "E5A00D"
        "RAKUTEN TV" -> "BF0000"
        "STREMIO" -> "7B5CE1"
        "ROKU" -> "6F1AB1"
        else -> "FF3030"
    }
    return "https://cdn.simpleicons.org/$slug/$color"
}

private fun streamingLogoFallbackMark(name: String): String = when (name.uppercase()) {
    "NETFLIX" -> "N"
    "PRIME VIDEO" -> "➤"
    "DISNEY+" -> "✦"
    "MAX" -> "M"
    "APPLE TV" -> ""
    "PARAMOUNT+" -> "★"
    "HULU" -> "H"
    "PEACOCK" -> "●"
    "CRUNCHYROLL" -> "◉"
    "YOUTUBE" -> "▶"
    "OSN+" -> "OSN+"
    "CANAL+" -> "CANAL+"
    "TUBI" -> "T"
    "PLUTO TV" -> "P"
    "PLEX" -> "P"
    "RAKUTEN TV" -> "R"
    "STREMIO" -> "S"
    "ROKU" -> "R"
    else -> "•"
}

internal fun streamingBrandColor(name: String): Color = when (name.uppercase()) {
    "NETFLIX" -> Color(0xFFE50914)
    "PRIME VIDEO" -> Color(0xFF39A8FF)
    "DISNEY+" -> Color(0xFF65AFFF)
    "MAX" -> Color(0xFF8CB7FF)
    "APPLE TV" -> Color(0xFFF1F5FA)
    "PARAMOUNT+" -> Color(0xFF42A5F5)
    "HULU" -> Color(0xFF1CE783)
    "PEACOCK" -> Color(0xFFFFB44A)
    "CRUNCHYROLL" -> Color(0xFFFF8A24)
    "OSN+" -> Color(0xFFE600A9)
    "CANAL+" -> Color(0xFFFFFFFF)
    "TUBI" -> Color(0xFFFFFFFF)
    "PLUTO TV" -> Color(0xFFFFFFFF)
    "PLEX" -> Color(0xFFE5A00D)
    "RAKUTEN TV" -> Color(0xFFBF0000)
    "STREMIO" -> Color(0xFF7B5CE1)
    "ROKU" -> Color(0xFF6F1AB1)
    else -> Color(0xFFFF3030)
}


@Composable
private fun LiliHomeFeatureCard(
    title: String,
    subtitle: String,
    eyebrow: String,
    icon: ImageVector,
    accent: Color,
    surface: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier.fillMaxWidth()
            .height(142.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(surface, surface.copy(red = (surface.red + 0.08f).coerceAtMost(1f)))
                )
            )
            .border(
                if (focused) 2.dp else 1.dp,
                if (focused) accent else Color.White.copy(alpha = .20f),
                RoundedCornerShape(20.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .tvRemoteFocus("HOME").clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent.copy(alpha = .20f),
            modifier = Modifier.align(Alignment.TopEnd).size(66.dp)
        )
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(eyebrow, color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = .6.sp)
            Text(subtitle, color = Color.White.copy(alpha = .74f), fontSize = 9.sp, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("DÉCOUVRIR", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Icon(Icons.Filled.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun HomeCircleShortcut(symbol: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape)
            .background(Color(0x66202D45))
            .border(1.dp, SoftWhite.copy(alpha = .22f), CircleShape)
            .tvRemoteFocus("HOME").clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = SoftWhite, fontSize = 20.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun HomeMovieFeed(
    platforms: List<String>,
    onSelectPlatform: (String) -> Unit,
    onSelectSection: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var live by remember { mutableStateOf<List<M3uChannel>>(emptyList()) }
    var films by remember { mutableStateOf<List<M3uChannel>>(emptyList()) }
    var series by remember { mutableStateOf<List<M3uChannel>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        loading = true
        val catalogues = withContext(Dispatchers.IO) {
            listOf(
                runCatching { loadHomeCatalog(context, "LIVE TV") }.getOrDefault(emptyList()),
                runCatching { loadHomeCatalog(context, "FILMS") }.getOrDefault(emptyList()),
                runCatching { loadHomeCatalog(context, "SERIES") }.getOrDefault(emptyList())
            )
        }
        live = catalogues[0]
        films = catalogues[1]
        series = catalogues[2]
        loading = false
    }

    if (loading) {
        Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
            Text("CHARGEMENT DE VOTRE CINÉMA…", color = SoftWhite.copy(alpha = .7f), fontSize = 11.sp)
        }
    } else {
        val featured = films.firstOrNull { it.logo.startsWith("http", true) }
        if (featured != null) {
            Box(
                Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF111C30))
            ) {
                AsyncImage(
                    model = featured.logo, contentDescription = featured.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                    listOf(Color(0xF007101F), Color(0x6607101F), Color(0x0807101F))
                )))
                Column(
                    Modifier.align(Alignment.CenterStart).fillMaxWidth(.62f).padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("À LA UNE", color = Color(0xFFF0D08A), fontSize = 9.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(featured.name, color = Color.White, fontSize = 25.sp,
                        fontWeight = FontWeight.Black, maxLines = 2)
                    Text("Découvrez votre sélection cinéma", color = SoftWhite.copy(alpha = .8f),
                        fontSize = 11.sp, maxLines = 2)
                    var heroFocused by remember { mutableStateOf(false) }
                    Box(Modifier.clip(CircleShape)
                        .background(if (heroFocused) Color(0xFFB8860B) else Color(0xFF2864D8))
                        .border(if (heroFocused) 3.dp else 1.dp,
                            if (heroFocused) Color(0xFFFFD36A) else Color.Transparent, CircleShape)
                        .onFocusChanged { heroFocused = it.isFocused }.focusable().tvRemoteFocus("HOME").clickable { onSelectSection("FILMS") }
                        .padding(horizontal = 17.dp, vertical = 9.dp)) {
                        Text("DÉCOUVRIR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Text(
                "Aucun film avec affiche disponible pour le moment.",
                color = SoftWhite.copy(alpha = .65f),
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("MES PLATEFORMES", color = SoftWhite, fontSize = 14.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(platforms, key = { it }) { platform ->
                    var focused by remember(platform) { mutableStateOf(false) }
                    val brandColor = streamingBrandColor(platform)
                    Box(
                        Modifier.height(38.dp).widthIn(min = 70.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (focused) Color(0x332B66B8) else Color.Transparent)
                            .border(if (focused) 1.dp else 0.dp,
                                if (focused) Color(0xFFFFD36A) else Color.Transparent,
                                RoundedCornerShape(7.dp))
                            .onFocusChanged { focused = it.isFocused }
                            .focusable().tvRemoteFocus("HOME")
                            .clickable { onSelectPlatform(platform) }
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            platform,
                            color = brandColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.35.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        val feedSections = buildHomeFeedSections(live, films, series)
        feedSections.forEach { row ->
            HomeFeedRow(row.title, row.channels, row.circular) { onSelectSection(row.openSection) }
        }
        }

}

@Composable
private fun HomeFeedRow(
    title: String,
    channels: List<M3uChannel>,
    circular: Boolean,
    onOpen: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        var headerFocused by remember(title) { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth().clip(CircleShape)
            .background(if (headerFocused) Color(0x44B8860B) else Color.Transparent)
            .border(if (headerFocused) 2.dp else 1.dp,
                if (headerFocused) Color(0xFFFFD36A) else Color.Transparent, CircleShape)
            .onFocusChanged { headerFocused = it.isFocused }.focusable().tvRemoteFocus("HOME").clickable(onClick = onOpen).padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = SoftWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("VOIR TOUT  ›", color = BlueGlow, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        if (channels.isEmpty()) {
            Text(
                "Aucun contenu dans cette rubrique pour le moment. Vérifiez vos abonnements ou ouvrez la rubrique.",
                color = SoftWhite.copy(alpha = .62f), fontSize = 10.sp,
                modifier = Modifier.tvRemoteFocus("HOME").clickable(onClick = onOpen).padding(vertical = 5.dp)
            )
        } else LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(channels.take(16), key = { it.streamUrl + title }) { channel ->
                val shape = if (circular) CircleShape else RoundedCornerShape(9.dp)
                var focused by remember(channel.streamUrl) { mutableStateOf(false) }
                Column(Modifier.width(if (circular) 88.dp else 112.dp)
                    .clip(if (circular) CircleShape else RoundedCornerShape(13.dp))
                    .background(if (focused) Color(0x55B8860B) else Color.Transparent)
                    .border(if (focused) 3.dp else 1.dp,
                        if (focused) Color(0xFFFFD36A) else Color.Transparent,
                        if (circular) CircleShape else RoundedCornerShape(13.dp))
                    .onFocusChanged { focused = it.isFocused }.focusable().tvRemoteFocus("HOME").clickable(onClick = onOpen).padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.fillMaxWidth().height(if (circular) 88.dp else 148.dp)
                        .clip(shape).background(Color(0xAA101827))
                        .border(if (focused) 2.dp else 1.dp,
                            if (focused) Color(0xFFFFD36A) else SoftWhite.copy(alpha = .16f), shape),
                        contentAlignment = Alignment.Center) {
                        if (channel.logo.startsWith("http", true)) {
                            AsyncImage(model = channel.logo, contentDescription = channel.name,
                                contentScale = if (circular) ContentScale.Fit else ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(shape))
                        } else {
                            Text(channel.name.take(1).uppercase(), color = BlueGlow, fontSize = 30.sp,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(channel.name, color = SoftWhite, fontSize = 10.sp, maxLines = 2,
                        fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun HomeContentRow(
    title: String,
    subtitle: String,
    section: String,
    onOpen: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var channels by remember(section) { mutableStateOf<List<M3uChannel>>(emptyList()) }
    var loading by remember(section) { mutableStateOf(true) }
    var loadError by remember(section) { mutableStateOf("") }

    LaunchedEffect(section) {
        loading = true
        loadError = ""
        try {
            channels = loadHomeCatalog(context, section)
        } catch (error: Exception) {
            channels = emptyList()
            loadError = error.message ?: "Erreur de chargement"
        } finally {
            loading = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().tvRemoteFocus("HOME").clickable(onClick = onOpen),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = SoftWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                if (subtitle.isNotBlank()) Text(subtitle, color = SoftWhite.copy(alpha = .62f), fontSize = 10.sp)
            }
            Text("VOIR TOUT  ›", color = BlueGlow, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        when {
            loading -> Text("Chargement du catalogue…", color = SoftWhite.copy(alpha = .65f), fontSize = 11.sp)
            channels.isEmpty() -> Text(
                if (loadError.isNotBlank()) "Catalogue indisponible : $loadError"
                else "Aucun contenu disponible dans cette catégorie.",
                color = SoftWhite.copy(alpha = .58f), fontSize = 11.sp
            )
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(channels.take(18), key = { it.streamUrl }) { channel ->
                    val isLive = section.equals("LIVE TV", ignoreCase = true) || section.equals("LIVE", ignoreCase = true)
                    val artworkShape = if (isLive) CircleShape else RoundedCornerShape(10.dp)
                    val artworkHeight = if (isLive) 92.dp else 142.dp
                    Column(
                        Modifier.width(if (isLive) 92.dp else 104.dp).tvRemoteFocus("HOME").clickable(onClick = onOpen),
                        horizontalAlignment = if (isLive) Alignment.CenterHorizontally else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(artworkHeight)
                                .background(Color(0xAA10101B), artworkShape)
                                .border(1.dp, SoftWhite.copy(alpha = .18f), artworkShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (channel.logo.isNotBlank()) {
                                AsyncImage(
                                    model = channel.logo,
                                    contentDescription = channel.name,
                                    contentScale = if (isLive) ContentScale.Fit else ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(artworkShape).padding(if (isLive) 9.dp else 0.dp)
                                )
                            } else {
                                Text(
                                    channel.name.take(1).uppercase(),
                                    color = BlueGlow,
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            channel.name,
                            color = SoftWhite,
                            fontSize = 10.sp,
                            maxLines = 2,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

private fun launchStreamingApp(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName)
    if (intent != null) {
        context.startActivity(intent)
    } else {
        android.widget.Toast.makeText(context, "Cette application n’est pas installée sur cet appareil.", android.widget.Toast.LENGTH_SHORT).show()
    }
}

internal fun isNetworkConnected(context: android.content.Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return isUsableInternetConnection(
        hasInternetCapability = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
        isValidated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        hasWifi = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
        hasEthernet = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
        hasMobileData = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
        hasVpn = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    )
}


internal fun isUsableInternetConnection(
    hasInternetCapability: Boolean,
    isValidated: Boolean,
    hasWifi: Boolean,
    hasEthernet: Boolean,
    hasMobileData: Boolean = false,
    hasVpn: Boolean = false
): Boolean = hasInternetCapability && isValidated &&
    isSupportedNetworkConnected(hasWifi, hasEthernet, hasMobileData, hasVpn)


internal fun isSupportedNetworkConnected(
    hasWifi: Boolean,
    hasEthernet: Boolean,
    hasMobileData: Boolean = false,
    hasVpn: Boolean = false
): Boolean = hasWifi || hasEthernet || hasMobileData || hasVpn


/** Curated cinematic wallpapers are independent of IPTV subscriptions, so Home is never left as a flat gradient. */
internal fun lili8kHomeBackgroundImages(): List<String> = listOf(
    "https://images.unsplash.com/photo-1747582362221-a460909fafea?auto=format&fit=crop&w=3840&h=2160&q=90",
    "https://images.unsplash.com/photo-1758404196311-70c62a445e9c?auto=format&fit=crop&w=3840&h=2160&q=90",
    "https://images.unsplash.com/photo-1732631486925-8f7e9924f993?auto=format&fit=crop&w=3840&h=2160&q=90",
    "https://images.unsplash.com/photo-1763198216825-06c985c712a2?auto=format&fit=crop&w=3840&h=2160&q=90"
)

/**
 * Screensaver uses a separate Unsplash-licensed photo catalogue and independent rotation.
 * These sources are delivered at up to 3000px wide; do not label them as native 4K originals.
 */
internal fun lili8kScreensaverBackgroundImages(): List<String> = listOf(
    "https://images.unsplash.com/photo-1676744625189-48f9f6ad077f?auto=format&fit=crop&fm=jpg&ixid=NHwxMjA3fDA%3D&ixlib=rb-4.1.0&q=60&w=3000",
    "https://images.unsplash.com/photo-1743653537429-a94889a6fd47?auto=format&fit=crop&fm=jpg&ixid=NHwxMjA3fDA%3D&ixlib=rb-4.1.0&q=60&w=3000",
    "https://images.unsplash.com/photo-1716915548261-6ed1899806b9?auto=format&fit=crop&fm=jpg&ixid=M3wxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8fA%3D%3D&ixlib=rb-4.1.0&q=60&w=3000",
    "https://images.unsplash.com/photo-1789539382502-b49e96773a43?auto=format&fit=crop&fm=jpg&ixid=NHwxMjA3fDA%3D&ixlib=rb-4.1.0&q=60&w=3000",
    // Additional free-to-use Unsplash photos; request up to 3000px wide, not native-4K claims.
    "https://images.unsplash.com/photo-1775240192702-cde977efa383?auto=format&fit=crop&fm=jpg&ixid=NHwxMjA3fDA%3D&ixlib=rb-4.1.0&q=60&w=3000",
    "https://images.unsplash.com/photo-1778400064085-09aa306f55eb?auto=format&fit=crop&fm=jpg&ixid=NHwxMjA3fDA%3D&ixlib=rb-4.1.0&q=60&w=3000",
    "https://images.unsplash.com/photo-1718147155878-e2baab858e74?auto=format&fit=crop&fm=jpg&ixid=NHwxMjA3fDA%3D&ixlib=rb-4.1.0&q=60&w=3000",
    "https://images.unsplash.com/photo-1502800535574-504b47810f39?auto=format&fit=crop&fm=jpg&ixid=NHwxMjA3fDA%3D&ixlib=rb-4.1.0&q=60&w=3000"
)

/** Color palettes follow the wallpaper catalogue so every saved index remains safe. */
internal fun lili8kBackgroundPalettes(): List<List<Color>> {
    return (0 until 8).map { index ->
        val shift = (index % 5) * 2
        val deep = android.graphics.Color.HSVToColor(floatArrayOf(218f + shift, 0.76f, 0.12f + shift / 100f))
        val glow = android.graphics.Color.HSVToColor(floatArrayOf(211f + shift, 0.62f, 0.28f + shift / 100f))
        listOf(Color(deep), Color(glow))
    }
}


private fun fetchLatestLiliUpdate(currentVersion: String): LiliUpdateInfo? {
    val connection = (URL("https://api.github.com/repos/rokhoualin-cyber/LILI8K/releases/latest")
        .openConnection() as HttpURLConnection).apply {
        connectTimeout = 7000
        readTimeout = 7000
        requestMethod = "GET"
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "LILI8K-Android")
    }
    return try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
        val release = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        if (release.optBoolean("draft", true)) return null
        val version = release.optString("tag_name").removePrefix("v").trim()
        if (version.isBlank() || !isLiliVersionNewer(version, currentVersion)) return null
        val assets = release.optJSONArray("assets") ?: return null
        val apkUrl = (0 until assets.length()).asSequence()
            .mapNotNull { assets.optJSONObject(it) }
            .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
            ?.optString("browser_download_url").orEmpty()
        if (!apkUrl.startsWith("https://")) null else LiliUpdateInfo(version, apkUrl)
    } catch (_: Exception) {
        null
    } finally {
        connection.disconnect()
    }
}

internal fun isLiliVersionNewer(remote: String, current: String): Boolean {
    fun parts(value: String) = value.removePrefix("v").substringBefore("-")
        .split(".").map { it.toIntOrNull() ?: 0 }
    val left = parts(remote)
    val right = parts(current)
    for (index in 0 until maxOf(left.size, right.size)) {
        val a = left.getOrElse(index) { 0 }
        val b = right.getOrElse(index) { 0 }
        if (a != b) return a > b
    }
    return false
}
