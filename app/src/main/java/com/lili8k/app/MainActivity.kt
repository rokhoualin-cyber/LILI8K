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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.focusable
import coil.ImageLoader
import coil.decode.SvgDecoder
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
    val brandImageLoader = remember(context) {
        ImageLoader.Builder(context).components { add(SvgDecoder.Factory()) }.build()
    }
    val sections = listOf("HOME", "LIVE TV", "FILMS", "SERIES", "KIDS", "SPORT", "REPLAY")
    var selected by remember { mutableStateOf("HOME") }
    var selectedPlatform by remember { mutableStateOf<String?>(null) }
    var showExitConfirmation by remember { mutableStateOf(false) }
    var intro by remember { mutableStateOf(true) }
    BackHandler(enabled = !intro) {
        if (selectedPlatform != null) selectedPlatform = null
        else if (selected != "HOME") selected = "HOME" else showExitConfirmation = true
    }
    var currentTime by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    var networkConnected by remember { mutableStateOf(isNetworkConnected(context)) }
    var updateInfo by remember { mutableStateOf<LiliUpdateInfo?>(null) }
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
    var backgroundIndex by remember { mutableIntStateOf(0) }
    val backgrounds = remember { lili8kBackgroundPalettes() }
    LaunchedEffect(Unit) {
        backgroundImages = withContext(Dispatchers.IO) {
            val subscribedArtwork = runCatching {
                lili8kHomeBackgroundImages() +
                    (loadHomeCatalog(context, "FILMS") + loadHomeCatalog(context, "SERIES"))
                        .mapNotNull { channel -> channel.logo.takeIf { it.startsWith("http", ignoreCase = true) } }
            }.getOrDefault(emptyList())
            val seriesArtwork = runCatching {
                loadWorldEpisodes().mapNotNull { it.imageUrl }
            }.getOrDefault(emptyList())
            (subscribedArtwork + seriesArtwork)
                .filter { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
                .distinct()
        }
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

    if (showExitConfirmation) {
        AlertDialog(
            onDismissRequest = { showExitConfirmation = false },
            title = { Text("QUITTER LILI8K ?") },
            text = { Text("Voulez-vous vraiment quitter l’application ?") },
            confirmButton = {
                TextButton(onClick = { (context as? Activity)?.finish() }) { Text("QUITTER") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmation = false }) { Text("ANNULER") }
            }
        )
    }

    updateInfo?.let { update ->
        AlertDialog(
            onDismissRequest = { updateInfo = null },
            title = { Text("Nouvelle mise à jour disponible") },
            text = { Text("LILI8K ${update.version} est disponible. Téléchargez le fichier APK puis confirmez son installation dans Android. Vos abonnements et paramètres sont conservés lors d'une mise à jour compatible.") },
            confirmButton = {
                TextButton(onClick = {
                    updateInfo = null
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl)))
                    }
                }) { Text("TÉLÉCHARGER") }
            },
            dismissButton = { TextButton(onClick = { updateInfo = null }) { Text("PLUS TARD") } }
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
                modifier = Modifier.fillMaxSize().alpha(0.78f)
            )
        }
        if (intro) {
            IntroCinemaScreen()
        } else if (selectedPlatform != null) {
            ChannelBrowserScreen(section = "FILMS", onBack = { selectedPlatform = null }, platformBrand = selectedPlatform)
        } else if (selected == "JEUX") {
            GamesScreen(onBack = { selected = "HOME" })
        } else if (selected == "SEARCH") {
            SmartSearchScreen(onBack = { selected = "HOME" })
        } else if (selected == "AI CINEMA") {
            AiCinemaScreen(onBack = { selected = "HOME" })
        } else if (selected in listOf("CULTURE", "PLANÈTE", "LIVRES", "MUSIQUE", "ACTUS", "FAMILLE")) {
            val hubTab = when (selected) {
                "PLANÈTE" -> "PLANÈTE"
                "LIVRES" -> "LIVRES"
                "MUSIQUE" -> "MUSIQUE"
                "ACTUS" -> "ACTUALITÉS"
                "FAMILLE" -> "ENFANTS"
                else -> "CULTURE"
            }
            EntertainmentHubScreen(onBack = { selected = "HOME" }, initialTab = hubTab)
        } else if (selected == "CHAÎNES OUVERTES") {
            WorldDiscoveryScreen(onBack = { selected = "HOME" }, initialTab = "CHAÎNES")
        } else if (selected == "CINÉMA" || selected == "WORLD") {
            WorldDiscoveryScreen(onBack = { selected = "HOME" })
        } else if (selected == "DOCS") {
            DocumentaryScreen(onBack = { selected = "HOME" })
        } else if (selected == "ISLAM") {
            IslamicCenterScreen(onBack = { selected = "HOME" })
        } else if (selected == "SETTINGS") {
            SubscriptionScreen(onBack = { selected = "HOME" })
        } else if (selected == "SPORT") {
            SportCenterScreen(
                onBack = { selected = "HOME" },
                onOpenSportDocs = { selected = "DOCUMENTAIRES SPORT" },
                onOpenSportChannels = { selected = "SPORT LIVE" }
            )
        } else if (selected == "SPORT LIVE") {
            ChannelBrowserScreen(section = "SPORT", onBack = { selected = "SPORT" })
        } else if (selected == "DOCUMENTAIRES" || selected == "DOCUMENTAIRES SPORT") {
            DocumentaryScreen(
                onBack = { selected = if (selected == "DOCUMENTAIRES SPORT") "SPORT" else "HOME" },
                sportOnly = selected == "DOCUMENTAIRES SPORT"
            )
        } else if (selected in listOf("LIVE TV", "FILMS", "SERIES", "KIDS", "REPLAY")) {
            ChannelBrowserScreen(section = selected, onBack = { selected = "HOME" })
        } else {
            LiliCinemaHome(
                currentTime = currentTime,
                networkConnected = networkConnected,
                brandImageLoader = brandImageLoader,
                onSelectSection = { selected = it },
                onSelectPlatform = { selectedPlatform = it }
            )
        }
    }
}

@Composable
private fun LiliTopNavItem(
    label: String,
    section: String,
    onSelectSection: (String) -> Unit
) {
    var focused by remember(section) { mutableStateOf(false) }
    Text(
        text = label,
        color = if (focused) Color(0xFFFFD36A) else SoftWhite,
        fontSize = 13.sp,
        fontWeight = if (focused) FontWeight.ExtraBold else FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(18.dp))
            .background(if (focused) Color(0xFF17365B) else Color.Transparent)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) Color(0xFFFFD36A) else Color.Transparent,
                shape = RoundedCornerShape(18.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onSelectSection(section) }
            .padding(horizontal = 11.dp, vertical = 11.dp)
    )
}

@Composable
private fun LiliCinemaHome(
    currentTime: String,
    networkConnected: Boolean,
    brandImageLoader: ImageLoader,
    onSelectSection: (String) -> Unit,
    onSelectPlatform: (String) -> Unit
) {
    var showSections by remember { mutableStateOf(false) }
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
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(painter = painterResource(id = R.drawable.lili8k_logo_mark),
                    contentDescription = "LILI8K", modifier = Modifier.size(38.dp))
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Text("LILI 8K", color = Color(0xFFF0D08A), fontSize = 17.sp,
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
                    LiliTopNavItem("LIVE TV", "LIVE TV", onSelectSection)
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
                Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0x66202D45))
                    .border(1.dp, SoftWhite.copy(alpha = .25f), CircleShape)
                    .clickable { showSections = !showSections }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Menu, contentDescription = "Toutes les rubriques",
                        tint = SoftWhite, modifier = Modifier.size(18.dp))
                }
                Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0x66202D45))
                    .border(1.dp, SoftWhite.copy(alpha = .25f), CircleShape)
                    .clickable { onSelectSection("SETTINGS") }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Settings, contentDescription = "Réglages",
                        tint = SoftWhite, modifier = Modifier.size(17.dp))
                }
            }
            HomeMovieFeed(platforms = platforms, brandImageLoader = brandImageLoader,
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
                    Text("✕", color = Silver, fontSize = 20.sp,
                        modifier = Modifier.clickable { showSections = false }.padding(5.dp))
                }
                sections.forEach { (key, label) ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(Color(0x442D4568)).clickable {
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
            .clickable(onClick = onClick)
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
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = SoftWhite, fontSize = 20.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun HomeMovieFeed(
    platforms: List<String>,
    brandImageLoader: ImageLoader,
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
        val featured = films.firstOrNull { it.logo.startsWith("http", true) } ?: films.firstOrNull()
        if (featured != null) {
            Box(
                Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF111C30))
            ) {
                if (featured.logo.startsWith("http", true)) {
                    AsyncImage(
                        model = featured.logo, contentDescription = featured.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                    listOf(Color(0xE607101F), Color(0x5507101F), Color(0x1107101F))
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
                    Box(Modifier.clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF2864D8)).clickable { onSelectSection("FILMS") }
                        .padding(horizontal = 17.dp, vertical = 9.dp)) {
                        Text("DÉCOUVRIR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF142A49), Color(0xFF263C62)))),
                contentAlignment = Alignment.CenterStart) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("VOTRE CINÉMA", color = Color(0xFFF0D08A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Films, séries et découvertes", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Text("Ajoutez une source pour afficher vos affiches et nouveautés.", color = SoftWhite.copy(alpha = .75f), fontSize = 10.sp)
                }
            }
        }

        if (films.isNotEmpty()) HomeFeedRow("SÉLECTION DE FILMS", films, false) { onSelectSection("FILMS") }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("MES PLATEFORMES", color = SoftWhite, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically) {
                items(platforms, key = { it }) { platform ->
                    var logoFailed by remember(platform) { mutableStateOf(false) }
                    var focused by remember(platform) { mutableStateOf(false) }
                    Column(
                        Modifier.width(112.dp).height(82.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (focused) Color(0xFF172B49) else Color(0x66101A2B))
                            .border(
                                width = if (focused) 2.dp else 1.dp,
                                color = if (focused) Color(0xFFFFD36A) else Color(0x557F91AA),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .onFocusChanged { focused = it.isFocused }
                            .focusable()
                            .clickable { onSelectPlatform(platform) }
                            .padding(horizontal = 7.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            if (streamingLogoUrl(platform).isNotBlank() && !logoFailed) {
                                AsyncImage(
                                    model = streamingLogoUrl(platform),
                                    contentDescription = platform,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(38.dp),
                                    imageLoader = brandImageLoader,
                                    onError = { logoFailed = true }
                                )
                            } else {
                                Text(
                                    streamingLogoFallbackMark(platform),
                                    color = streamingBrandColor(platform),
                                    fontSize = if (platform == "OSN+" || platform == "CANAL+") 18.sp else 28.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            platform,
                            color = if (focused) Color(0xFFFFD36A) else SoftWhite,
                            fontSize = 10.sp,
                            fontWeight = if (focused) FontWeight.ExtraBold else FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (live.isNotEmpty()) HomeFeedRow("FOOTBALL LIVE", live, true) { onSelectSection("SPORT LIVE") }
        if (films.isNotEmpty()) {
            HomeFeedRow("WESTERN", films.filter { (it.group + " " + it.name).contains("western", true) }, false) { onSelectSection("FILMS") }
            HomeFeedRow("ANIMAL", films.filter { listOf("animal","nature","wild").any { k -> (it.group + " " + it.name).contains(k, true) } }, false) { onSelectSection("FILMS") }
            HomeFeedRow("HOLLYWOOD", films.filter { (it.group + " " + it.name).contains("hollywood", true) }, false) { onSelectSection("FILMS") }
            HomeFeedRow("DRAMA", films.filter { (it.group + " " + it.name).contains("drama", true) }, false) { onSelectSection("FILMS") }
            HomeFeedRow("ROMANCE", films.filter { listOf("romance","romantic","love").any { k -> (it.group + " " + it.name).contains(k, true) } }, false) { onSelectSection("FILMS") }
        }
        if (series.isNotEmpty()) {
            HomeFeedRow("NEW SERIES", series, false) { onSelectSection("SERIES") }
            HomeFeedRow("ANIME", (films + series).filter { (it.group + " " + it.name).contains("anime", true) }, false) { onSelectSection("SERIES") }
            HomeFeedRow("KIDS", series.filter { listOf("kids","cartoon","animation").any { k -> (it.group + " " + it.name).contains(k, true) } }, false) { onSelectSection("KIDS") }
        }
        if (films.isNotEmpty()) {
            HomeFeedRow("AFRICA EN SÉANCE", films.filter { listOf("africa","african","alger","morocco","tunisia").any { k -> (it.group + " " + it.name).contains(k, true) } }, false) { onSelectSection("FILMS") }
            HomeFeedRow("ACTION MOVIES", films.filter { (it.group + " " + it.name).contains("action", true) }, false) { onSelectSection("FILMS") }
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
    if (channels.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onOpen),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = SoftWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("VOIR TOUT  ›", color = BlueGlow, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(channels.take(16), key = { it.streamUrl + title }) { channel ->
                val shape = if (circular) CircleShape else RoundedCornerShape(9.dp)
                Column(Modifier.width(if (circular) 88.dp else 112.dp).clickable(onClick = onOpen),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.fillMaxWidth().height(if (circular) 88.dp else 148.dp)
                        .clip(shape).background(Color(0xAA101827))
                        .border(1.dp, SoftWhite.copy(alpha = .16f), shape),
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
            Modifier.fillMaxWidth().clickable(onClick = onOpen),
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
                        Modifier.width(if (isLive) 92.dp else 104.dp).clickable(onClick = onOpen),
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
    "https://images.unsplash.com/photo-1604975701397-6365ccbd028a?auto=format&fit=crop&w=2400&q=85",
    "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?auto=format&fit=crop&w=2400&q=85",
    "https://images.unsplash.com/photo-1440404653325-ab127d49abc1?auto=format&fit=crop&w=2400&q=85",
    "https://images.unsplash.com/photo-1478720568477-152d9b164e26?auto=format&fit=crop&w=2400&q=85"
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
