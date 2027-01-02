package com.zizocinema.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Night = ZizoColors.Obsidian
private val BlueGlow = ZizoColors.ChampagneGold
private val Silver = ZizoColors.SilverText
private val SoftWhite = ZizoColors.IvoryText

private data class ZizoUpdateInfo(val version: String, val downloadUrl: String)

internal const val ZIZO_UPDATE_API_URL =
    "https://api.github.com/repos/rokhoualin-cyber/LILI8K/releases/latest"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZizoTheme {
                Surface(color = Night) { ZizoHome() }
            }
        }
    }
}

@Composable
private fun ZizoHome() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val appearancePrefs = remember(context) {
        context.getSharedPreferences("zizo_appearance", Context.MODE_PRIVATE)
    }
    var uiLanguage by remember {
        mutableStateOf(
            context.getSharedPreferences("zizo_ui", Context.MODE_PRIVATE)
                .getString("language", "fr").orEmpty()
        )
    }
    remember(context) {
        ImageLoader.Builder(context).components { add(SvgDecoder.Factory()) }.build()
    }
    var selected by remember { mutableStateOf("HOME") }
    var selectedPlatform by remember { mutableStateOf<String?>(null) }
    var showExitConfirmation by remember { mutableStateOf(false) }
    var intro by remember { mutableStateOf(true) }
    BackHandler(enabled = !intro) {
        if (selectedPlatform != null) selectedPlatform = null
        else if (selected != "HOME") selected = "HOME" else showExitConfirmation = true
    }
    var currentTime by remember {
        mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
    }
    var networkConnected by remember { mutableStateOf(isNetworkConnected(context)) }
    var updateInfo by remember { mutableStateOf<ZizoUpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            networkConnected = isNetworkConnected(context)
            delay(10_000)
        }
    }
    LaunchedEffect(Unit) {
        delay(7_500)
        updateInfo = withContext(Dispatchers.IO) { fetchLatestZizoUpdate(BuildConfig.VERSION_NAME) }
    }

    var wallpaperIndex by remember {
        mutableIntStateOf(appearancePrefs.getInt("background_index", 0))
    }
    val backgrounds = remember { zizoBackgroundPalettes() }
    val localWallpapers = ZizoWallpapers.gallery

    LaunchedEffect(Unit) {
        delay(3800)
        intro = false
    }
    // Smooth automatic 4K 3D wallpaper rotation every 22 seconds
    LaunchedEffect(Unit) {
        while (true) {
            delay(22_000)
            val next = (wallpaperIndex + 1) % localWallpapers.size
            wallpaperIndex = next
            appearancePrefs.edit().putInt("background_index", next).apply()
        }
    }

    if (showExitConfirmation) {
        AlertDialog(
            onDismissRequest = { showExitConfirmation = false },
            containerColor = ZizoColors.ObsidianElevated,
            titleContentColor = ZizoColors.ChampagneBright,
            textContentColor = ZizoColors.SilverText,
            title = {
                Text("QUITTER Zizo Cinéma ?", fontFamily = ZizoFonts.Display, fontWeight = FontWeight.Bold)
            },
            text = { Text("Voulez-vous vraiment quitter l’application ?") },
            confirmButton = {
                TextButton(onClick = { (context as? Activity)?.finish() }) {
                    Text("QUITTER", color = ZizoColors.ChampagneGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmation = false }) {
                    Text("ANNULER", color = ZizoColors.SilverText)
                }
            }
        )
    }

    updateInfo?.let { update ->
        AlertDialog(
            onDismissRequest = { updateInfo = null },
            containerColor = ZizoColors.ObsidianElevated,
            titleContentColor = ZizoColors.ChampagneBright,
            textContentColor = ZizoColors.SilverText,
            title = {
                Text("Mise à jour disponible", fontFamily = ZizoFonts.Display, fontWeight = FontWeight.Bold)
            },
            text = {
                Text("Zizo Cinéma ${update.version} est disponible.")
            },
            confirmButton = {
                TextButton(onClick = {
                    updateInfo = null
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl)))
                    }
                }) { Text("TÉLÉCHARGER", color = ZizoColors.ChampagneGold, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { updateInfo = null }) {
                    Text("PLUS TARD", color = ZizoColors.SilverText)
                }
            }
        )
    }

    val isPreview = LocalInspectionMode.current

    CompositionLocalProvider(
        LocalLayoutDirection provides if (uiLanguage == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(backgrounds[wallpaperIndex.mod(backgrounds.size)]))
        ) {
            // Smoothly crossfading 4K 3D luxury wallpapers (always instant & offline-ready)
            Crossfade(
                targetState = ZizoWallpapers.at(wallpaperIndex),
                animationSpec = tween(durationMillis = 1200),
                label = "wallpaper-crossfade"
            ) { drawableRes ->
                val previewPainter = if (isPreview) painterResource(drawableRes) else null
                AsyncImage(
                    model = drawableRes,
                    contentDescription = null,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.88f)
                )
            }
            // Streaming-grade scrim: keeps wallpapers atmospheric while text and rows stay crisp.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to ZizoColors.Obsidian.copy(alpha = 0.84f),
                        0.24f to ZizoColors.Obsidian.copy(alpha = 0.46f),
                        0.62f to ZizoColors.Obsidian.copy(alpha = 0.58f),
                        1f to ZizoColors.ObsidianDeep.copy(alpha = 0.96f)
                    )
                )
            )
            // Soft amber glow anchor in the top-right corner.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to ZizoColors.ChampagneGold.copy(alpha = 0.10f),
                        0.22f to Color.Transparent,
                        1f to Color.Transparent
                    )
                )
            )

            if (intro) {
                IntroCinemaScreen()
            } else if (selectedPlatform != null) {
                ChannelBrowserScreen(
                    section = "FILMS",
                    onBack = { selectedPlatform = null },
                    platformBrand = selectedPlatform
                )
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
            } else if (selected == "SETTINGS") {
                SubscriptionScreen(onBack = {
                    uiLanguage = context.getSharedPreferences("zizo_ui", Context.MODE_PRIVATE)
                        .getString("language", "fr").orEmpty()
                    selected = "HOME"
                })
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
                ChannelBrowserScreen(section = selected, onBack = { selected = "HOME" })
            } else {
                ZizoCinemaHome(
                    currentTime = currentTime,
                    networkConnected = networkConnected,
                    onNextWallpaper = {
                        val next = (wallpaperIndex + 1) % localWallpapers.size
                        wallpaperIndex = next
                        appearancePrefs.edit().putInt("background_index", next).apply()
                    },
                    onSelectSection = { selected = it },
                    onSelectPlatform = { selectedPlatform = it }
                )
            }
        }
    }
}

/**
 * Streaming-style top navigation pill. Active and focused states are unmistakable and
 * remain readable from a TV viewing distance.
 */
@Composable
private fun ZizoTopNavItem(
    icon: ImageVector,
    label: String,
    section: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onSelectSection: (String) -> Unit
) {
    var focused by remember(section) { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.06f else 1f,
        animationSpec = spring(),
        label = "nav-scale"
    )
    Row(
        modifier = Modifier
            .then(modifier)
            .minimumInteractiveComponentSize()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(50))
            .background(
                when {
                    focused -> ZizoColors.ChampagneGold.copy(alpha = 0.24f)
                    active -> ZizoColors.ChampagneGold.copy(alpha = 0.16f)
                    else -> Color.Transparent
                }
            )
            .border(
                1.dp,
                when {
                    focused -> ZizoColors.ChampagneGold
                    active -> ZizoColors.ChampagneGold.copy(alpha = 0.55f)
                    else -> Color.Transparent
                },
                RoundedCornerShape(50)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onSelectSection(section) }
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (focused || active) ZizoColors.ChampagneGold else ZizoColors.SilverText.copy(alpha = 0.88f),
            modifier = Modifier.size(17.dp)
        )
        Text(
            label,
            color = if (focused || active) ZizoColors.IvoryText else ZizoColors.SilverText.copy(alpha = 0.88f),
            fontFamily = ZizoFonts.Display,
            fontSize = 11.sp,
            fontWeight = if (focused || active) FontWeight.Bold else FontWeight.SemiBold,
            letterSpacing = 1.0.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ZizoCinemaHome(
    currentTime: String,
    networkConnected: Boolean,
    onNextWallpaper: () -> Unit,
    onSelectSection: (String) -> Unit,
    onSelectPlatform: (String) -> Unit
) {
    var showSections by remember { mutableStateOf(false) }
    val platforms = listOf(
        "NETFLIX", "PRIME VIDEO", "DISNEY+", "MAX", "APPLE TV",
        "PARAMOUNT+", "HULU", "PEACOCK", "CRUNCHYROLL", "YOUTUBE", "OSN+", "CANAL+"
    )
    val sections = listOf(
        "LIVE TV" to "Live TV",
        "CHAÎNES OUVERTES" to "Chaînes ouvertes",
        "FILMS" to "Films",
        "SERIES" to "Séries",
        "SPORT" to "Sport",
        "REPLAY" to "Replay",
        "KIDS" to "Kids",
        "CINÉMA" to "Cinéma",
        "DOCS" to "Documentaires",
        "CULTURE" to "Culture",
        "LIVRES" to "Livres",
        "MUSIQUE" to "Musique",
        "ACTUS" to "Actualités",
        "JEUX" to "Quiz",
        "FAMILLE" to "Famille",
        "ISLAM" to "Espace islamique",
        "SETTINGS" to "Réglages"
    )
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // ── Top bar ─────────────────────────────────────────────────────
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 26.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ZizoBrandEmblem(size = 38.dp, ringWidth = 1.2.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            "ZIZO",
                            color = ZizoColors.IvoryText,
                            fontFamily = ZizoFonts.Display,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 3.2.sp,
                            maxLines = 1
                        )
                        Text(
                            "CINÉMA",
                            color = ZizoColors.ChampagneGold,
                            fontFamily = ZizoFonts.Display,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 4.0.sp,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.width(4.dp))

                Row(
                    Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ZizoTopNavItem(Icons.Filled.LiveTv, "LIVE", "LIVE TV", onSelectSection = onSelectSection)
                    ZizoTopNavItem(Icons.Filled.Movie, "FILMS", "FILMS", onSelectSection = onSelectSection)
                    ZizoTopNavItem(Icons.Filled.Tv, "SÉRIES", "SERIES", onSelectSection = onSelectSection)
                    ZizoTopNavItem(Icons.Filled.ChildCare, "KIDS", "KIDS", onSelectSection = onSelectSection)
                    ZizoTopNavItem(Icons.Filled.SportsSoccer, "SPORT", "SPORT", onSelectSection = onSelectSection)
                    ZizoTopNavItem(Icons.Filled.MovieFilter, "MONDE", "WORLD", onSelectSection = onSelectSection)
                    ZizoTopNavItem(Icons.Filled.MenuBook, "ISLAM", "ISLAM", onSelectSection = onSelectSection)
                    ZizoTopNavItem(Icons.Filled.Menu, "PLUS", "MORE", modifier = Modifier.testTag("home_menu_button"), onSelectSection = { showSections = true })
                }

                // Compact status + quick actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ZizoColors.GlassSurface)
                            .border(1.dp, ZizoColors.GlassSubtleBorder, RoundedCornerShape(50))
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (networkConnected) ZizoColors.EmeraldLive else ZizoColors.CrimsonError)
                        )
                        Text(
                            currentTime,
                            color = ZizoColors.IvoryText,
                            fontFamily = ZizoFonts.Display,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ZizoColors.GlassSurface)
                            .border(1.dp, ZizoColors.GlassSubtleBorder, CircleShape)
                            .testTag("home_wallpaper_button")
                            .clickable { onNextWallpaper() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = "Changer le fond",
                            tint = ZizoColors.ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ZizoColors.GlassSurface)
                            .border(1.dp, ZizoColors.GlassSubtleBorder, CircleShape)
                            .testTag("home_settings_button")
                            .clickable { onSelectSection("SETTINGS") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = "Réglages",
                            tint = ZizoColors.IvoryText.copy(alpha = 0.92f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // ── Scrollable streaming catalog ─────────────────────────────────
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                // Hero spotlight
                ZizoCinemaHero(
                    onOpenFilms = { onSelectSection("FILMS") },
                    onOpenLive = { onSelectSection("LIVE TV") },
                    onMore = { showSections = true }
                )

                // Quick section rail: mirrors Netflix/Prime category rails and makes every
                // destination visible without hunting through a hidden menu.
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ZizoSectionHeader(
                        title = "Explorer",
                        eyebrow = "CATÉGORIES",
                        subtitle = "Chaînes, films, séries, sport et bien plus",
                        modifier = Modifier.padding(horizontal = 26.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 26.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(quickCategories) { (section, label, symbol) ->
                            ZizoTopCategoryChip(
                                label = label,
                                symbol = symbol,
                                onClick = { onSelectSection(section) }
                            )
                        }
                    }
                }

                // Premium platforms strip
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ZizoSectionHeader(
                        title = "Plateformes",
                        eyebrow = "COLLECTIONS",
                        subtitle = "Accédez directement aux catalogues par plateforme",
                        modifier = Modifier.padding(horizontal = 26.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 26.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(platforms) { platform ->
                            ZizoPlatformCard(platform = platform, onClick = { onSelectPlatform(platform) })
                        }
                    }
                }

                // Content rows — large landscape cards, strong headers, per-row identity.
                HomeContentRow(
                    title = "Films à la une",
                    eyebrow = "CINÉMA",
                    subtitle = "Les derniers films de vos abonnements",
                    section = "FILMS",
                    accent = ZizoColors.ChampagneGold,
                    onOpen = { onSelectSection("FILMS") }
                )
                HomeContentRow(
                    title = "Séries à binge-watcher",
                    eyebrow = "SÉRIES",
                    subtitle = "Saisons complètes et épisodes à la demande",
                    section = "SERIES",
                    accent = ZizoColors.VioletGlow,
                    onOpen = { onSelectSection("SERIES") }
                )
                HomeContentRow(
                    title = "En direct maintenant",
                    eyebrow = "LIVE",
                    subtitle = "Des centaines de chaînes en temps réel",
                    section = "LIVE TV",
                    accent = ZizoColors.EmeraldLive,
                    live = true,
                    onOpen = { onSelectSection("LIVE TV") }
                )
            }
        }

        // ── Full sections sheet ──────────────────────────────────────────────
        if (showSections) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.66f))
                    .clickable { showSections = false }
            )
            Row(
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.92f)
                    .width(360.dp)
                    .padding(end = 14.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(ZizoColors.ObsidianSurface.copy(alpha = 0.98f))
                    .border(1.dp, ZizoColors.GlassBorder, RoundedCornerShape(28.dp))
                    .clickable(enabled = false) {}
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "TOUTES LES SECTIONS",
                                color = ZizoColors.ChampagneGold,
                                fontFamily = ZizoFonts.Display,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.2.sp
                            )
                            Text(
                                "Explorer Zizo",
                                color = SoftWhite,
                                fontFamily = ZizoFonts.Display,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(ZizoColors.GlassSurface)
                                .clickable { showSections = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Fermer", tint = Silver, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(
                        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        sections.forEach { (key, label) ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        showSections = false
                                        onSelectSection(key)
                                    }
                                    .padding(vertical = 12.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(ZizoColors.ChampagneGold.copy(alpha = 0.85f))
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    label,
                                    color = SoftWhite.copy(alpha = 0.94f),
                                    fontFamily = ZizoFonts.Display,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.weight(1f))
                                Text("›", color = ZizoColors.ChampagneGold.copy(alpha = 0.9f), fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Quick category destinations shown as bold chips under the hero. */
private val quickCategories = listOf(
    Triple("LIVE TV", "Live TV", "●"),
    Triple("FILMS", "Films", "▶"),
    Triple("SERIES", "Séries", "◆"),
    Triple("SPORT", "Sport", "⚽"),
    Triple("KIDS", "Kids", "★"),
    Triple("CINÉMA", "Cinéma", "✦"),
    Triple("DOCS", "Docs", "◉"),
    Triple("ISLAM", "Islam", "☪"),
    Triple("REPLAY", "Replay", "↺"),
    Triple("CHAÎNES OUVERTES", "Ouvertes", "⊕")
)

@Composable
private fun ZizoTopCategoryChip(
    label: String,
    symbol: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.05f else 1f, spring(), label = "chip-scale")
    Row(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (focused) ZizoColors.ChampagneGold.copy(alpha = 0.22f)
                else ZizoColors.GlassSurface
            )
            .border(
                1.dp,
                if (focused) ZizoColors.ChampagneGold else ZizoColors.GlassSubtleBorder,
                RoundedCornerShape(16.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            symbol,
            color = if (focused) ZizoColors.ChampagneGold else ZizoColors.ChampagneBright,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            label,
            color = ZizoColors.IvoryText,
            fontFamily = ZizoFonts.Display,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun ZizoPlatformCard(
    platform: String,
    onClick: () -> Unit
) {
    var focused by remember(platform) { mutableStateOf(false) }
    val brand = streamingBrandColor(platform)
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, spring(), label = "platform-scale")
    Column(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .width(148.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        brand.copy(alpha = if (focused) 0.30f else 0.14f),
                        ZizoColors.ObsidianSurface
                    )
                )
            )
            .border(
                1.5.dp,
                if (focused) brand else ZizoColors.GlassSubtleBorder,
                RoundedCornerShape(18.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(brand.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                val logo = streamingLogoUrl(platform)
                if (logo.isNotBlank()) {
                    AsyncImage(
                        model = logo,
                        contentDescription = platform,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        platform.take(1),
                        color = brand,
                        fontFamily = ZizoFonts.Display,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Text(
                "›",
                color = if (focused) brand else ZizoColors.MutedSlate,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                platform,
                color = ZizoColors.IvoryText,
                fontFamily = ZizoFonts.Display,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                "Catalogue",
                color = ZizoColors.MutedSlate,
                fontFamily = ZizoFonts.Body,
                fontSize = 10.sp,
                maxLines = 1
            )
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
private fun HomeContentRow(
    title: String,
    eyebrow: String,
    subtitle: String,
    section: String,
    accent: Color,
    live: Boolean = false,
    onOpen: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var channels by remember(section) { mutableStateOf<List<M3uChannel>>(emptyList()) }
    var loading by remember(section) { mutableStateOf(true) }

    LaunchedEffect(section) {
        loading = true
        try {
            channels = loadHomeCatalog(context, section)
        } catch (_: Exception) {
            channels = emptyList()
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("home_row_${section.lowercase().replace(' ', '_')}"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ZizoSectionHeader(
            title = title,
            eyebrow = eyebrow,
            subtitle = subtitle,
            accent = accent,
            actionLabel = "Tout voir",
            onAction = onOpen,
            modifier = Modifier.padding(horizontal = 26.dp)
        )
        when {
            loading -> LazyRow(
                contentPadding = PaddingValues(horizontal = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(4) { index ->
                    ZizoHomeSkeletonCard(accent = accent, index = index)
                }
            }
            channels.isEmpty() -> Box(Modifier.padding(horizontal = 26.dp)) {
                ZizoGlassPanel(
                    modifier = Modifier.fillMaxWidth().height(92.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            Modifier.size(42.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("＋", color = accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Ajoutez votre abonnement pour remplir cette rangée",
                                color = ZizoColors.IvoryText,
                                fontFamily = ZizoFonts.Display,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(
                                "Vos contenus $title apparaîtront ici automatiquement.",
                                color = ZizoColors.MutedSlate,
                                fontFamily = ZizoFonts.Body,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        ZizoFilterPill(
                            text = "Réglages",
                            selected = false,
                            onClick = { onOpen() },
                            accent = accent
                        )
                    }
                }
            }
            else -> LazyRow(
                contentPadding = PaddingValues(horizontal = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(channels.take(14)) { channel ->
                    ZizoHomeContentCard(channel = channel, accent = accent, live = live, onClick = onOpen)
                }
            }
        }
    }
}

@Composable
private fun ZizoHomeSkeletonCard(accent: Color, index: Int) {
    val alpha = 0.055f + (index % 3) * 0.018f
    Box(
        Modifier
            .width(248.dp)
            .height(140.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(ZizoColors.ObsidianSurface.copy(alpha = 0.88f))
            .border(1.dp, ZizoColors.GlassSubtleBorder, RoundedCornerShape(20.dp))
    ) {
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.62f)
                .height(14.dp)
                .padding(start = 14.dp)
                .background(accent.copy(alpha = alpha + 0.05f), RoundedCornerShape(50))
        )
    }
}

@Composable
private fun ZizoHomeContentCard(
    channel: M3uChannel,
    accent: Color,
    live: Boolean,
    onClick: () -> Unit
) {
    var focused by remember(channel.streamUrl) { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.055f else 1f, spring(), label = "home-card-scale")
    val groupLabel = channel.group.takeIf { it.isNotBlank() }?.take(22)
    Box(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .width(248.dp)
            .height(140.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(ZizoColors.ObsidianSurface)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) accent else ZizoColors.GlassSubtleBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .testTag("home_card_${channel.streamUrl.hashCode()}")
    ) {
        val art = channel.logo.takeIf { it.startsWith("http", ignoreCase = true) }
        if (art != null) {
            AsyncImage(
                model = art,
                contentDescription = channel.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.42f),
                                ZizoColors.ObsidianElevated,
                                ZizoColors.Obsidian
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    channel.name.trim().take(2).uppercase().ifBlank { "Z" },
                    color = Color.White.copy(alpha = 0.20f),
                    fontFamily = ZizoFonts.Display,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        // Cinematic legibility scrim
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.34f),
                    0.45f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.88f)
                )
            )
        )
        // Badge
        if (live) {
            Row(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(1.dp, ZizoColors.EmeraldLive.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(ZizoColors.EmeraldLive))
                Text(
                    "EN DIRECT",
                    color = ZizoColors.IvoryText,
                    fontFamily = ZizoFonts.Display,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp
                )
            }
        } else if (!groupLabel.isNullOrBlank()) {
            Text(
                groupLabel.uppercase(),
                color = ZizoColors.IvoryText.copy(alpha = 0.92f),
                fontFamily = ZizoFonts.Display,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.0.sp,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }
        // Play affordance on focus
        if (focused) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Text("▶", color = ZizoColors.Obsidian, fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                channel.name,
                color = Color.White,
                fontFamily = ZizoFonts.Display,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                if (live) "Chaîne en direct" else "Appuyez pour ouvrir la sélection",
                color = Color.White.copy(alpha = 0.72f),
                fontFamily = ZizoFonts.Body,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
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

internal fun zizoBackgroundPalettes(): List<List<Color>> = listOf(
    // Sapphire broadcast — deep cobalt glass
    listOf(Color(0xFF04070E), Color(0xFF081426), Color(0xFF0D2244)),
    // Violet nebula — electric indigo
    listOf(Color(0xFF05060F), Color(0xFF0D0B28), Color(0xFF241750)),
    // Browse teal — midnight ocean
    listOf(Color(0xFF03080B), Color(0xFF061C22), Color(0xFF0B3A46)),
    // Emerald live — premium jade
    listOf(Color(0xFF03090B), Color(0xFF071D1A), Color(0xFF0E3D32)),
    // Hero cinema — amber projector & ruby haze
    listOf(Color(0xFF06070E), Color(0xFF141225), Color(0xFF3B2414)),
    // Intro premiere — burnished gold & violet
    listOf(Color(0xFF08060E), Color(0xFF171128), Color(0xFF33203D)),
    // Gold stage — warm amber glass
    listOf(Color(0xFF07060C), Color(0xFF1A1220), Color(0xFF3A2415))
)

private fun fetchLatestZizoUpdate(currentVersion: String): ZizoUpdateInfo? {
    val connection = (URL(ZIZO_UPDATE_API_URL)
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
        if (version.isBlank() || !isZizoVersionNewer(version, currentVersion)) return null
        val assets = release.optJSONArray("assets") ?: return null
        val apkUrl = (0 until assets.length()).asSequence()
            .mapNotNull { assets.optJSONObject(it) }
            .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
            ?.optString("browser_download_url").orEmpty()
        if (!apkUrl.startsWith("https://")) null else ZizoUpdateInfo(version, apkUrl)
    } catch (_: Exception) {
        null
    } finally {
        connection.disconnect()
    }
}

/**
 * Modern cinematic hero card: a dark auditorium washed in warm projector light,
 * framed with a glass amber border and electric typography.
 */
@Composable
private fun ZizoCinemaHero(
    onOpenFilms: () -> Unit,
    onOpenLive: () -> Unit,
    onMore: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_cinema)
    } else {
        null
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp)
            .height(310.dp)
            .testTag("home_cinema_hero")
            .clip(RoundedCornerShape(28.dp))
            .background(ZizoColors.ObsidianSurface)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        ZizoColors.ChampagneGold.copy(alpha = 0.80f),
                        Color.White.copy(alpha = 0.12f),
                        ZizoColors.ChampagneGold.copy(alpha = 0.35f)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
    ) {
        AsyncImage(
            model = R.drawable.img_hero_cinema,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Cinematic left-to-right scrim so copy remains ultra legible over the artwork.
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Color(0xF2030710),
                    0.46f to Color(0xB8030710),
                    1f to Color(0x1A030710)
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.55f to Color.Transparent,
                    1f to Color(0xCC030710)
                )
            )
        )
        // Floating "featured" label
        Row(
            Modifier
                .align(Alignment.TopStart)
                .padding(start = 28.dp, top = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ZizoColors.ChampagneGold)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    "À LA UNE",
                    color = ZizoColors.Obsidian,
                    fontFamily = ZizoFonts.Display,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
            }
            Text(
                "ZIZO CINÉMA · STREAMING PREMIUM",
                color = Color.White.copy(alpha = 0.86f),
                fontFamily = ZizoFonts.Display,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 28.dp, end = 28.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Tout votre cinéma.\nUne seule application.",
                color = Color.White,
                fontFamily = ZizoFonts.Display,
                fontSize = 31.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 36.sp,
                maxLines = 2
            )
            Text(
                "Films, séries, live TV et sport réunis dans une expérience pensée pour le grand écran.",
                color = ZizoColors.SilverText.copy(alpha = 0.94f),
                fontFamily = ZizoFonts.Body,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(0.62f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ZizoCtaButton(
                    text = "Voir les films",
                    onClick = onOpenFilms,
                    leadingSymbol = "▶"
                )
                ZizoGlassPillButton(
                    text = "● Live TV",
                    onClick = onOpenLive,
                    accent = ZizoColors.EmeraldLive
                )
                ZizoGlassPillButton(
                    text = "Explorer",
                    onClick = onMore,
                    accent = ZizoColors.ChampagneGold
                )
            }
        }
    }
}

@Composable
private fun ZizoGlassPillButton(
    text: String,
    onClick: () -> Unit,
    accent: Color = ZizoColors.ChampagneGold
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, spring(), label = "glass-pill-scale")
    Row(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(50))
            .background(if (focused) accent.copy(alpha = 0.26f) else Color(0x99101827))
            .border(1.dp, if (focused) accent else Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text.uppercase(),
            color = Color.White,
            fontFamily = ZizoFonts.Display,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
            maxLines = 1
        )
    }
}

internal fun isZizoVersionNewer(remote: String, current: String): Boolean {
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
