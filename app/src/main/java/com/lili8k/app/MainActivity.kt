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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
private val RoyalBlue = Color(0xFF7652C8)
private val BlueGlow = Color(0xFF9A7BFF)
private val Silver = Color(0xFFC7D0DC)
private val SoftWhite = Color(0xFFF1F5FA)

/** Shared streaming-service identity colors used by the redesigned catalog headers. */
internal fun streamingBrandColor(platform: String): Color = when (platform.trim().uppercase()) {
    "NETFLIX" -> Color(0xFFE50914)
    "PRIME VIDEO" -> Color(0xFF55B8FF)
    "DISNEY+" -> Color(0xFF75A7FF)
    "MAX" -> Color(0xFF9B7CFF)
    "APPLE TV" -> Color(0xFFEAF2FF)
    "PARAMOUNT+" -> Color(0xFF78B8FF)
    "OSN+" -> Color(0xFF8E7BFF)
    "CANAL+" -> Color(0xFF65DDF2)
    "HULU" -> Color(0xFF5CE0A1)
    "PEACOCK" -> Color(0xFFFFA6D6)
    "CRUNCHYROLL" -> Color(0xFFFFA45B)
    "YOUTUBE" -> Color(0xFFFF5A5A)
    else -> Color(0xFF65DDF2)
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
        // Do not download entire IPTV VOD/series catalogues just to decorate the home screen.
        // Large provider lists can contain tens of thousands of entries and must only load
        // when the user opens the corresponding section.
        backgroundImages = withContext(Dispatchers.IO) {
            runCatching { loadWorldEpisodes().mapNotNull { it.imageUrl } }
                .getOrDefault(emptyList())
                .filter { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
                .distinct()
        }
        val savedIndex = context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
            .getInt("background_index", 0)
        backgroundIndex = savedIndex.mod(backgrounds.size)
    }
    LaunchedEffect(Unit) {
        delay(2800)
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

    Box(
        modifier = Modifier.fillMaxSize()
            .background(Brush.linearGradient(backgrounds[backgroundIndex % backgrounds.size]))
    ) {
        backgroundImages.getOrNull(if (backgroundImages.isEmpty()) -1 else backgroundIndex % backgroundImages.size)?.let { artworkUrl ->
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.62f)
            )
        }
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
            LiliSmartAssistantScreen(onBack = { selected = "HOME" }, onNavigate = { destination, contentQuery ->
                pendingBrowserQuery = contentQuery
                selected = destination
            }, onOpenDiagnostics = { selected = "SMART DIAG" })
        } else if (selected == "SETTINGS") {
            SubscriptionScreen(onBack = { selected = "HOME" })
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
            ChannelBrowserScreen(section = selected, initialQuery = pendingBrowserQuery.orEmpty(), onBack = {
                pendingBrowserQuery = null
                selected = "HOME"
            })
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

@Composable
private fun LiliTopNavItem(
    icon: ImageVector,
    label: String,
    section: String,
    onSelectSection: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable { onSelectSection(section) }
            .padding(horizontal = 5.dp, vertical = 4.dp),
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
    val sections = listOf(
        "HOME" to "ACCUEIL", "LIVE TV" to "DIRECT", "FILMS" to "CINÉMA",
        "SERIES" to "SÉRIES", "SPORT" to "SPORT", "REPLAY" to "REPLAY",
        "KIDS" to "ENFANTS", "WORLD" to "LILI WORLD", "ISLAM" to "LILI ISLAMIC",
        "DOCS" to "DOCUMENTAIRES", "CULTURE" to "CULTURE", "LIVRES" to "LIVRES",
        "MUSIQUE" to "MUSIQUE", "ACTUS" to "ACTUALITÉS", "JEUX" to "JEUX & QUIZ",
        "FAMILLE" to "ESPACE FAMILLE", "LILI AI" to "LILI AI", "SETTINGS" to "ABONNEMENTS"
    )
    val platforms = listOf("NETFLIX", "PRIME VIDEO", "DISNEY+", "MAX", "APPLE TV", "PARAMOUNT+", "OSN+", "CANAL+")
    val scenes = listOf(
        "https://images.unsplash.com/photo-1519608487953-e999c86e7455?w=1920&q=90",
        "https://images.unsplash.com/photo-1534796636912-3b95b3ab5986?w=1920&q=90",
        "https://images.unsplash.com/photo-1462331940025-496dfbfc7564?w=1920&q=90",
        "https://images.unsplash.com/photo-1470770841072-f978cf4d019e?w=1920&q=90",
        "https://images.unsplash.com/photo-1518837695005-2083093ee35b?w=1920&q=90",
        "https://images.unsplash.com/photo-1519681393784-d120267933ba?w=1920&q=90",
        "https://images.unsplash.com/photo-1500534314209-a25ddb2bd429?w=1920&q=90"
    )
    var sceneIndex by remember { mutableIntStateOf(0) }
    var selectedMenu by remember { mutableStateOf("LIVE TV") }
    LaunchedEffect(Unit) {
        while (true) {
            delay(35_000)
            sceneIndex = (sceneIndex + 1) % scenes.size
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF07101F))) {
        AsyncImage(
            model = scenes[sceneIndex],
            contentDescription = "LILI8K cinematic background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(
            Brush.horizontalGradient(
                0f to Color(0xF5071020), 0.30f to Color(0xC9071020),
                0.68f to Color(0x44071020), 1f to Color(0x88071020)
            )
        ))
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(0f to Color(0x77030A16), 0.48f to Color.Transparent, 1f to Color(0xE8071020))
        ))

        Row(Modifier.fillMaxSize().padding(start = 38.dp, end = 42.dp, top = 26.dp, bottom = 24.dp)) {
            Column(Modifier.width(205.dp).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painter = painterResource(id = R.drawable.lili8k_logo_mark),
                        contentDescription = "LILI8K", modifier = Modifier.size(43.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("LILI8K", color = Color(0xFFEAF8FF), fontSize = 22.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 2.5.sp)
                        Text("ENTERTAINMENT", color = Color(0xFF53DDF2), fontSize = 8.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    }
                }
                Spacer(Modifier.height(34.dp))
                Text("EXPLORER", color = Color(0xFF7D91AA), fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 2.5.sp)
                Spacer(Modifier.height(13.dp))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    sections.filter { it.first != "HOME" }.forEach { item ->
                        val active = selectedMenu == item.first
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
                                .background(if (active) Color(0x3347D9F1) else Color.Transparent)
                                .clickable {
                                    selectedMenu = item.first
                                    onSelectSection(item.first)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (active) Box(Modifier.width(3.dp).height(18.dp)
                                .background(Color(0xFF53DDF2), RoundedCornerShape(3.dp)))
                            else Spacer(Modifier.width(3.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(item.second, color = if (active) Color(0xFF7DEBFA) else Color(0xFFE3EAF3),
                                fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 1.sp)
                        }
                    }
                }
                Text(if (networkConnected) "● CONNECTÉ" else "● HORS LIGNE",
                    color = if (networkConnected) Color(0xFF7BE0B1) else Color(0xFFFFC078),
                    fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            }

            Spacer(Modifier.width(44.dp))
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("VOTRE UNIVERS, SANS LIMITES", color = Color(0xFFD9E8F6),
                        fontSize = 10.sp, letterSpacing = 2.2.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(currentTime, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Light)
                }
                Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.Center) {
                    Text("L’EXPÉRIENCE", color = Color(0xFFB7D8E8), fontSize = 13.sp,
                        letterSpacing = 4.sp, fontWeight = FontWeight.Medium)
                    Text("CINÉMA\nTOTALE", color = Color.White, fontSize = 54.sp,
                        lineHeight = 57.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Spacer(Modifier.height(16.dp))
                    Text("Films • Séries • Sport • Direct • Découvertes",
                        color = Color(0xFFD5E2EF), fontSize = 14.sp, letterSpacing = 0.4.sp)
                    Spacer(Modifier.height(27.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("DÉCOUVRIR LE DIRECT  ›", color = Color(0xFF68E5F4),
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp,
                            modifier = Modifier.clickable { onSelectSection("LIVE TV") }.padding(vertical = 10.dp))
                        Spacer(Modifier.width(28.dp))
                        Text("PARCOURIR LES FILMS  ›", color = Color.White,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp,
                            modifier = Modifier.clickable { onSelectSection("FILMS") }.padding(vertical = 10.dp))
                    }
                }
                Column {
                    Text("VOS PLATEFORMES", color = Color(0xFF91A8BF), fontSize = 9.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.5.sp)
                    Spacer(Modifier.height(13.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(25.dp)) {
                        platforms.forEach { platform ->
                            Text(platform, color = Color(0xFFEAF3FC), fontSize = 12.sp,
                                fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
                                modifier = Modifier.clickable { onSelectPlatform(platform) }.padding(vertical = 8.dp))
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    Text("NOUVEAUTÉS  •  DIRECT  •  VOTRE BIBLIOTHÈQUE",
                        color = Color(0xFF9FB4C9), fontSize = 9.sp, letterSpacing = 1.7.sp)
                }
            }
        }
    }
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
internal fun lili8kHomeBackgroundImages(): List<String> = emptyList()

/** Color palettes follow the wallpaper catalogue so every saved index remains safe. */
internal fun lili8kBackgroundPalettes(): List<List<Color>> {
    // 60 cinematic palettes: midnight blue, electric cyan, violet, teal and aurora tones.
    val families = listOf(214f, 190f, 263f, 174f, 228f, 285f, 202f, 155f)
    return (0 until 60).map { index ->
        val hue = families[index % families.size] + ((index / families.size) % 5) * 4.5f
        val deep = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.72f, 0.075f + (index % 4) * 0.012f))
        val glow = android.graphics.Color.HSVToColor(floatArrayOf(hue + 18f, 0.78f, 0.22f + (index % 5) * 0.025f))
        val accent = android.graphics.Color.HSVToColor(floatArrayOf(hue + 42f, 0.62f, 0.16f))
        listOf(Color(deep), Color(glow), Color(accent), Color(0xFF050A16))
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
