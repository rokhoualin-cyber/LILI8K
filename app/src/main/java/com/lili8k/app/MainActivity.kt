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
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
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

private val Night = Color(0xFF0B0309)
private val RoyalBlue = Color(0xFFE84A7F)
private val BlueGlow = Color(0xFFFF7FA8)
private val Silver = Color(0xFFD9BFCB)
private val SoftWhite = Color(0xFFFFF4EE)

private fun liliSceneResource(index: Int): Int = when (index.mod(4)) {
    0 -> R.drawable.lili8k_scene_01
    1 -> R.drawable.lili8k_scene_02
    2 -> R.drawable.lili8k_scene_03
    else -> R.drawable.lili8k_scene_04
}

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
    var uiLanguage by remember { mutableStateOf(context.getSharedPreferences("lili8k_ui", Context.MODE_PRIVATE).getString("language", "fr").orEmpty()) }
    val brandImageLoader = remember(context) {
        ImageLoader.Builder(context).components { add(SvgDecoder.Factory()) }.build()
    }
    val sections = listOf("HOME", "LIVE TV", "FILMS", "SERIES", "KIDS", "SPORT", "REPLAY")
    var selected by remember { mutableStateOf("HOME") }
    var pendingBrowserQuery by remember { mutableStateOf<String?>(null) }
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
            // Home decoration must never load full IPTV catalogues: only lightweight world artwork.
            runCatching { loadWorldEpisodes().mapNotNull { it.imageUrl } }
                .getOrDefault(emptyList())
                .filter { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
                .distinct()
        }
        val savedIndex = context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
            .getInt("background_index", 0)
        backgroundIndex = if (backgroundImages.isEmpty()) savedIndex.mod(backgrounds.size) else savedIndex.mod(backgroundImages.size)
    }
    LaunchedEffect(Unit) {
        delay(7000)
        intro = false
    }
    LaunchedEffect(backgroundImages) {
        while (true) {
            delay(60_000)
            val nextIndex = (backgroundIndex + 1) % backgrounds.size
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

    CompositionLocalProvider(LocalLayoutDirection provides if (uiLanguage == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
    Box(
        modifier = Modifier.fillMaxSize()
            .background(Brush.linearGradient(backgrounds[backgroundIndex.mod(backgrounds.size)]))
    ) {
        backgroundImages.getOrNull(backgroundIndex)?.let { artworkUrl ->
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.58f)
            )
        }
        Image(
            painter = painterResource(id = liliSceneResource(backgroundIndex)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(if (backgroundImages.isEmpty()) 0.82f else 0.42f)
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x331A0614), Color(0xAA0B0309)))))
        if (intro) {
            IntroCinemaScreen()
        } else if (selectedPlatform != null) {
            ChannelBrowserScreen(section = "FILMS", onBack = { selectedPlatform = null }, platformBrand = selectedPlatform)
        } else if (selected in listOf("CULTURE", "LIVRES", "MUSIQUE", "ACTUS", "JEUX", "FAMILLE")) {
            val hubTab = when (selected) {
                "LIVRES" -> "LIVRES"
                "MUSIQUE" -> "MUSIQUE"
                "ACTUS" -> "ACTUALITÉS"
                "JEUX" -> "QUIZ"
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
        } else if (selected == "SMART DIAG") {
            SmartDiagnosticsScreen(onBack = { selected = "LILI AI" })
        } else if (selected == "LILI AI") {
            LiliSmartAssistantScreen(
                onBack = { selected = "HOME" },
                onNavigate = { destination, contentQuery ->
                    pendingBrowserQuery = contentQuery
                    selected = destination
                },
                onOpenDiagnostics = { selected = "SMART DIAG" }
            )
        } else if (selected == "SETTINGS") {
            SubscriptionScreen(onBack = { uiLanguage = context.getSharedPreferences("lili8k_ui", Context.MODE_PRIVATE).getString("language", "fr").orEmpty(); selected = "HOME" })
        } else if (selected == "SPORT") {
            SportCenterScreen(
                onBack = { selected = "HOME" },
                onOpenSportDocs = { selected = "DOCUMENTAIRES SPORT" }
            )
        } else if (selected == "DOCUMENTAIRES" || selected == "DOCUMENTAIRES SPORT") {
            DocumentaryScreen(
                onBack = { selected = if (selected == "DOCUMENTAIRES SPORT") "SPORT" else "HOME" },
                sportOnly = selected == "DOCUMENTAIRES SPORT"
            )
        } else if (selected in listOf("LIVE TV", "FILMS", "SERIES", "KIDS", "REPLAY")) {
            ChannelBrowserScreen(
                section = selected,
                onBack = {
                    pendingBrowserQuery = null
                    selected = "HOME"
                },
                initialQuery = pendingBrowserQuery.orEmpty()
            )
        } else {
            LiliCinemaHome(
                currentTime = currentTime,
                networkConnected = networkConnected,
                onSelectSection = { selected = it },
                onSelectPlatform = { selectedPlatform = it }
            )
        }
    }
    }
}

@Composable
private fun LiliTopNavItem(
    icon: ImageVector,
    label: String,
    section: String,
    onSelectSection: (String) -> Unit
) {
    var focused by remember(section) { mutableStateOf(false) }
    val focusShape = RoundedCornerShape(9.dp)
    Column(
        modifier = Modifier
            .graphicsLayer { val scale = if (focused) 1.04f else 1f; scaleX = scale; scaleY = scale }
            .clip(focusShape)
            .background(if (focused) Color(0x66E84A7F) else Color.Transparent)
            .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFFFD3DE) else Color(0x40FF7FA8), focusShape)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onSelectSection(section) }
            .padding(horizontal = 9.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = label, tint = SoftWhite.copy(alpha = .92f),
            modifier = Modifier.size(19.dp))
        Text(label, color = SoftWhite, fontSize = 8.sp, fontWeight = FontWeight.Bold,
            maxLines = 1)
    }
}

@Composable
private fun LiliCinemaHome(
    currentTime: String,
    networkConnected: Boolean,
    onSelectSection: (String) -> Unit,
    onSelectPlatform: (String) -> Unit
) {
    var showSections by remember { mutableStateOf(false) }
    val platforms = listOf("NETFLIX", "PRIME VIDEO", "DISNEY+", "MAX", "APPLE TV", "PARAMOUNT+", "HULU", "PEACOCK", "CRUNCHYROLL", "YOUTUBE", "OSN+", "CANAL+")
    val sections = listOf(
        "LIVE TV" to "Télévision en direct", "CHAÎNES OUVERTES" to "Chaînes gratuites sans abonnement", "FILMS" to "Films", "SERIES" to "Séries",
        "SPORT" to "Sport", "REPLAY" to "Replay", "KIDS" to "Enfants & famille",
        "CINÉMA" to "Découverte du cinéma", "DOCS" to "Documentaires",
        "CULTURE" to "Culture & connaissances", "LIVRES" to "Livres & bibliothèque",
        "MUSIQUE" to "Musique & podcasts", "ACTUS" to "Actualités",
        "JEUX" to "Jeux & quiz", "FAMILLE" to "Espace famille",
        "ISLAM" to "Espace islamique",
        "LILI AI" to "LILI AI — assistant intelligent",
        "SMART DIAG" to "Diagnostic abonnements & chaînes",
        "SETTINGS" to "Réglages & abonnements"
    )
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Color(0xD91A0614), 0.48f to Color(0x401A0614), 1f to Color(0xB40B0309)
        )))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color(0x731A0614), 0.48f to Color.Transparent, 1f to Color(0xE60B0309)
        )))
        Column(
            Modifier.fillMaxSize().padding(horizontal = 34.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Image(painter = painterResource(id = R.drawable.lili8k_logo_mark),
                    contentDescription = "LILI8K", modifier = Modifier.size(46.dp))
                Spacer(Modifier.width(9.dp))
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("LILI ", color = Color(0xFFFFF4EE), fontSize = 19.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 2.2.sp, maxLines = 1)
                        Text("8K", color = Color(0xFFFF7FA8), fontSize = 19.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 2.2.sp, maxLines = 1)
                    }
                    Text("P E T A L   N O I R", color = Color(0xFF3FD6B0), fontSize = 6.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, maxLines = 1)
                }
                Spacer(Modifier.weight(1f))
                Icon(Icons.Filled.Wifi, contentDescription = "Wi-Fi",
                    tint = if (networkConnected) Color(0xFF3FD6B0) else Silver.copy(alpha = .65f),
                    modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(13.dp))
                Text(currentTime, color = SoftWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(14.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    LiliTopNavItem(Icons.Filled.LiveTv, "LIVE", "LIVE TV", onSelectSection)
                    LiliTopNavItem(Icons.Filled.Movie, "FILMS", "FILMS", onSelectSection)
                    LiliTopNavItem(Icons.Filled.Tv, "SÉRIES", "SERIES", onSelectSection)
                    LiliTopNavItem(Icons.Filled.ChildCare, "KIDS", "KIDS", onSelectSection)
                    LiliTopNavItem(Icons.Filled.SportsSoccer, "SPORT", "SPORT", onSelectSection)
                    LiliTopNavItem(Icons.Filled.MovieFilter, "LIRI WORLD", "WORLD", onSelectSection)
                    LiliTopNavItem(Icons.Filled.MenuBook, "LILI ISLAMIC", "ISLAM", onSelectSection)
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xCC2A0C24))
                    .border(1.dp, Color(0x66FF7FA8), CircleShape)
                    .clickable { showSections = !showSections }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Menu, contentDescription = "Toutes les rubriques",
                        tint = SoftWhite, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xCC2A0C24))
                    .border(1.dp, Color(0x66FF7FA8), CircleShape)
                    .clickable { onSelectSection("SETTINGS") }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Settings, contentDescription = "Réglages",
                        tint = SoftWhite, modifier = Modifier.size(19.dp))
                }
            }
            Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("VOS PLATEFORMES", color = SoftWhite.copy(alpha = .9f), fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        items(platforms) { platform ->
                            var platformFocused by remember(platform) { mutableStateOf(false) }
                            val platformShape = RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomEnd = 18.dp, bottomStart = 6.dp)
                            Box(
                                Modifier.width(104.dp).height(62.dp)
                                    .graphicsLayer { val scale = if (platformFocused) 1.05f else 1f; scaleX = scale; scaleY = scale }
                                    .clip(platformShape)
                                    .background(Brush.verticalGradient(listOf(Color(0xE62E0E27), Color(0xE6140513))))
                                    .border(if (platformFocused) 2.dp else 1.dp, if (platformFocused) Color(0xFFFFD3DE) else Color(0x40FF7FA8), platformShape)
                                    .onFocusChanged { platformFocused = it.isFocused }
                                    .focusable()
                                    .clickable { onSelectPlatform(platform) },
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = streamingLogoUrl(platform),
                                    contentDescription = platform,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                )
                            }
                        }
                    }
                }
                HomeContentRow(title = "DERNIERS FILMS", subtitle = "", section = "FILMS",
                    onOpen = { onSelectSection("FILMS") })
                HomeContentRow(title = "DERNIÈRES SÉRIES", subtitle = "", section = "SERIES",
                    onOpen = { onSelectSection("SERIES") })
            }
        }
        if (showSections) {
            Box(Modifier.fillMaxSize().background(Color(0xCC0B0309)).clickable { showSections = false })
            Column(Modifier.align(Alignment.TopEnd).fillMaxHeight().widthIn(min = 270.dp, max = 390.dp)
                .background(Color(0xF2260B20), RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp))
                .border(1.dp, Color(0x66FF7FA8), RoundedCornerShape(topStart = 26.dp, bottomStart = 26.dp))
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
                        .background(Color(0x5534102C)).clickable {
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
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 8.dp, bottomEnd = 24.dp, bottomStart = 8.dp))
            .background(
                Brush.linearGradient(
                    listOf(surface, surface.copy(red = (surface.red + 0.08f).coerceAtMost(1f)))
                )
            )
            .border(
                if (focused) 2.dp else 1.dp,
                if (focused) Color(0xFFFFD3DE) else accent.copy(alpha = .45f),
                RoundedCornerShape(topStart = 24.dp, topEnd = 8.dp, bottomEnd = 24.dp, bottomStart = 8.dp)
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


/** Home backgrounds are loaded from real series artwork returned by the TV schedule feed. */
internal fun lili8kHomeBackgroundImages(): List<String> = listOf(
    "https://images.unsplash.com/photo-1519608487953-e999c86e7455?w=960&q=80",
    "https://images.unsplash.com/photo-1500530855697-b586d89ba3ee?w=960&q=80",
    "https://images.unsplash.com/photo-1518837695005-2083093ee35b?w=960&q=80",
    "https://images.unsplash.com/photo-1470770841072-f978cf4d019e?w=960&q=80",
    "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=960&q=80",
    "https://images.unsplash.com/photo-1500534623283-312aade485b7?w=960&q=80"
)

/** Offline-safe cinematic gradients; used whenever subscription artwork is unavailable. */
internal fun lili8kBackgroundPalettes(): List<List<Color>> = listOf(
    listOf(Color(0xFF0B0309), Color(0xFF1A0614), Color(0xFF34102C)),
    listOf(Color(0xFF0B0309), Color(0xFF1F0820), Color(0xFF3F1438)),
    listOf(Color(0xFF07020A), Color(0xFF150614), Color(0xFF2C0D28)),
    listOf(Color(0xFF0B0309), Color(0xFF1A0614), Color(0xFF5A1B45)),
    listOf(Color(0xFF07020A), Color(0xFF0E1A18), Color(0xFF12423C)),
    listOf(Color(0xFF0B0309), Color(0xFF1C0718), Color(0xFF2E0E26)),
    listOf(Color(0xFF07020A), Color(0xFF150A1A), Color(0xFF3A1434)),
    listOf(Color(0xFF0B0309), Color(0xFF170616), Color(0xFF461539))
)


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
