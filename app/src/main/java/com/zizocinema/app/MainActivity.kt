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

    var backgroundImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var wallpaperIndex by remember {
        mutableIntStateOf(appearancePrefs.getInt("background_index", 0))
    }
    val backgrounds = remember { zizoBackgroundPalettes() }
    val localWallpapers = ZizoWallpapers.gallery

    LaunchedEffect(Unit) {
        backgroundImages = withContext(Dispatchers.IO) {
            val subscribedArtwork = runCatching {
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
    }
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
            // Subtle subscribed artwork whisper overlay if available
            backgroundImages.getOrNull(wallpaperIndex.mod(backgroundImages.size.coerceAtLeast(1)))?.let { artworkUrl ->
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.18f)
                )
            }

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
 * Frameless minimalist floating nav item — zero heavy boxes or harsh borders.
 */
@Composable
private fun ZizoTopNavItem(
    icon: ImageVector,
    label: String,
    section: String,
    onSelectSection: (String) -> Unit
) {
    var focused by remember(section) { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.08f else 1f,
        animationSpec = spring(),
        label = "nav-scale"
    )
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(14.dp))
            .background(if (focused) ZizoColors.ChampagneGold.copy(alpha = 0.16f) else Color.Transparent)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onSelectSection(section) }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (focused) ZizoColors.ChampagneBright else SoftWhite.copy(alpha = 0.86f),
            modifier = Modifier.size(19.dp)
        )
        Text(
            label,
            color = if (focused) ZizoColors.ChampagneBright else SoftWhite.copy(alpha = 0.78f),
            fontFamily = ZizoFonts.Display,
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            maxLines = 1
        )
        Box(
            Modifier
                .width(if (focused) 18.dp else 0.dp)
                .height(1.5.dp)
                .clip(RoundedCornerShape(50))
                .background(ZizoColors.ChampagneGold)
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
        // Ultra-subtle atmospheric vignette so 4K 3D wallpapers breathe fully
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to ZizoColors.Obsidian.copy(alpha = 0.62f),
                    0.35f to Color.Transparent,
                    0.65f to ZizoColors.Obsidian.copy(alpha = 0.25f),
                    1f to ZizoColors.Obsidian.copy(alpha = 0.88f)
                )
            )
        )

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Minimalist Floating Top Header — Zero Cluttered Boxes
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZizoBrandEmblem(size = 44.dp, ringWidth = 1.5.dp)
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        "Zizo Cinéma",
                        color = ZizoColors.ChampagneBright,
                        fontFamily = ZizoFonts.Display,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.2.sp,
                        maxLines = 1
                    )
                    Text(
                        "L'ART DU CINÉMA",
                        color = ZizoColors.ChampagneGold.copy(alpha = 0.85f),
                        fontFamily = ZizoFonts.Body,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 3.4.sp,
                        maxLines = 1
                    )
                }

                Spacer(Modifier.weight(1f))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ZizoTopNavItem(Icons.Filled.LiveTv, "LIVE", "LIVE TV", onSelectSection)
                    ZizoTopNavItem(Icons.Filled.Movie, "FILMS", "FILMS", onSelectSection)
                    ZizoTopNavItem(Icons.Filled.Tv, "SÉRIES", "SERIES", onSelectSection)
                    ZizoTopNavItem(Icons.Filled.ChildCare, "KIDS", "KIDS", onSelectSection)
                    ZizoTopNavItem(Icons.Filled.SportsSoccer, "SPORT", "SPORT", onSelectSection)
                    ZizoTopNavItem(Icons.Filled.MovieFilter, "WORLD", "WORLD", onSelectSection)
                    ZizoTopNavItem(Icons.Filled.MenuBook, "ISLAMIC", "ISLAM", onSelectSection)
                }

                Spacer(Modifier.width(8.dp))

                Icon(
                    Icons.Filled.Wifi,
                    contentDescription = "Wi-Fi",
                    tint = if (networkConnected) ZizoColors.EmeraldLive else Silver.copy(alpha = 0.45f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    currentTime,
                    color = SoftWhite.copy(alpha = 0.88f),
                    fontFamily = ZizoFonts.Display,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp
                )
                Spacer(Modifier.width(4.dp))

                // One-tap 4K 3D wallpaper switcher
                Box(
                    Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .testTag("home_wallpaper_button")
                        .clickable { onNextWallpaper() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = "Changer le fond 3D",
                        tint = ZizoColors.ChampagneGold,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box(
                    Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .testTag("home_menu_button")
                        .clickable { showSections = !showSections },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Menu,
                        contentDescription = "Rubriques",
                        tint = SoftWhite,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Box(
                    Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .testTag("home_settings_button")
                        .clickable { onSelectSection("SETTINGS") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = "Réglages",
                        tint = SoftWhite.copy(alpha = 0.90f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Spacious Minimalist Body — Lets the 4K 3D Art Shine
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                Spacer(Modifier.height(2.dp))

                // Cinematic spotlight hero — velvet noir, projector light & champagne typography
                ZizoCinemaHero()

                // Frameless Floating Platforms Strip
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "PLATEFORMES",
                        color = ZizoColors.ChampagneGold.copy(alpha = 0.90f),
                        fontFamily = ZizoFonts.Display,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.6.sp
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(platforms) { platform ->
                            var platformFocused by remember(platform) { mutableStateOf(false) }
                            val scale by animateFloatAsState(
                                targetValue = if (platformFocused) 1.12f else 1f,
                                animationSpec = spring(),
                                label = "platform-scale"
                            )
                            Box(
                                Modifier
                                    .width(92.dp)
                                    .height(50.dp)
                                    .graphicsLayer { scaleX = scale; scaleY = scale }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (platformFocused) ZizoColors.ChampagneGold.copy(alpha = 0.16f)
                                        else Color.White.copy(alpha = 0.05f)
                                    )
                                    .onFocusChanged { platformFocused = it.isFocused }
                                    .focusable()
                                    .clickable { onSelectPlatform(platform) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = streamingLogoUrl(platform),
                                    contentDescription = platform,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                HomeContentRow(
                    title = "FILMS",
                    section = "FILMS",
                    onOpen = { onSelectSection("FILMS") }
                )
                HomeContentRow(
                    title = "SÉRIES",
                    section = "SERIES",
                    onOpen = { onSelectSection("SERIES") }
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        // Sleek Frameless Obsidian Glass Drawer
        if (showSections) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(ZizoColors.Obsidian.copy(alpha = 0.65f))
                    .clickable { showSections = false }
            )
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxHeight()
                    .widthIn(min = 250.dp, max = 330.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ZizoColors.ObsidianDeep.copy(alpha = 0.94f),
                                ZizoColors.Obsidian.copy(alpha = 0.97f)
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ZizoBrandEmblem(size = 32.dp, ringWidth = 1.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "MENU",
                        color = ZizoColors.ChampagneBright,
                        fontFamily = ZizoFonts.Display,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.8.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { showSections = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fermer", tint = Silver, modifier = Modifier.size(20.dp))
                    }
                }
                sections.forEach { (key, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                showSections = false
                                onSelectSection(key)
                            }
                            .padding(vertical = 13.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            label,
                            color = SoftWhite.copy(alpha = 0.92f),
                            fontFamily = ZizoFonts.Display,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.4.sp
                        )
                        Spacer(Modifier.weight(1f))
                        Text("›", color = BlueGlow.copy(alpha = 0.78f), fontSize = 18.sp)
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
    section: String,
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                color = SoftWhite,
                fontFamily = ZizoFonts.Display,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.4.sp
            )
            Text(
                "TOUT  ›",
                color = BlueGlow,
                fontFamily = ZizoFonts.Display,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            )
        }
        when {
            loading -> Text(
                "…",
                color = ZizoColors.MutedSlate,
                fontSize = 14.sp
            )
            channels.isEmpty() -> Text(
                "Aucun contenu",
                color = SoftWhite.copy(alpha = 0.45f),
                fontSize = 12.sp
            )
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(channels.take(18), key = { it.streamUrl }) { channel ->
                    val isLive = section.equals("LIVE TV", ignoreCase = true) || section.equals("LIVE", ignoreCase = true)
                    val artworkShape = if (isLive) CircleShape else RoundedCornerShape(14.dp)
                    val artworkHeight = if (isLive) 92.dp else 156.dp
                    Column(
                        Modifier
                            .width(if (isLive) 92.dp else 110.dp)
                            .clickable(onClick = onOpen),
                        horizontalAlignment = if (isLive) Alignment.CenterHorizontally else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(artworkHeight)
                                .clip(artworkShape)
                                .background(Color.White.copy(alpha = 0.06f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (channel.logo.isNotBlank()) {
                                AsyncImage(
                                    model = channel.logo,
                                    contentDescription = channel.name,
                                    contentScale = if (isLive) ContentScale.Fit else ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(artworkShape).padding(if (isLive) 10.dp else 0.dp)
                                )
                            } else {
                                Text(
                                    channel.name.take(1).uppercase(),
                                    color = BlueGlow.copy(alpha = 0.85f),
                                    fontFamily = ZizoFonts.Display,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        Text(
                            channel.name,
                            color = SoftWhite.copy(alpha = 0.88f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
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

internal fun zizoHomeBackgroundImages(): List<String> = listOf(
    "https://images.unsplash.com/photo-1519608487953-e999c86e7455?w=1920&q=85",
    "https://images.unsplash.com/photo-1500530855697-b586d89ba3ee?w=1920&q=85",
    "https://images.unsplash.com/photo-1518837695005-2083093ee35b?w=1920&q=85",
    "https://images.unsplash.com/photo-1470770841072-f978cf4d019e?w=1920&q=85",
    "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=1920&q=85",
    "https://images.unsplash.com/photo-1500534623283-312aade485b7?w=1920&q=85"
)

internal fun zizoBackgroundPalettes(): List<List<Color>> = listOf(
    listOf(Color(0xFF00030A), Color(0xFF08142B), Color(0xFF0E2A47)),
    listOf(Color(0xFF00030A), Color(0xFF100A28), Color(0xFF1E1348)),
    listOf(Color(0xFF020610), Color(0xFF061B29), Color(0xFF0C3B4E)),
    listOf(Color(0xFF03040E), Color(0xFF0E112A), Color(0xFF1E1D4A)),
    listOf(Color(0xFF00030A), Color(0xFF071B2B), Color(0xFF16133B)),
    listOf(Color(0xFF02060F), Color(0xFF0D182F), Color(0xFF1A294B)),
    listOf(Color(0xFF00030A), Color(0xFF0A1228), Color(0xFF1F163E))
)

private fun fetchLatestZizoUpdate(currentVersion: String): ZizoUpdateInfo? {
    val connection = (URL("https://api.github.com/repos/rokhoualin-cyber/Zizo Cinéma/releases/latest")
        .openConnection() as HttpURLConnection).apply {
        connectTimeout = 7000
        readTimeout = 7000
        requestMethod = "GET"
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "Zizo Cinéma-Android")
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
 * Modern cinematic hero card: a dark velvet auditorium washed in warm projector light,
 * framed with an art-deco gold border and champagne typography.
 */
@Composable
private fun ZizoCinemaHero() {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_cinema)
    } else {
        null
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .testTag("home_cinema_hero")
            .clip(RoundedCornerShape(24.dp))
            .background(ZizoColors.ObsidianSurface)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        ZizoColors.ChampagneGold.copy(alpha = 0.75f),
                        ZizoColors.ChampagneGold.copy(alpha = 0.14f),
                        ZizoColors.SapphireGlow.copy(alpha = 0.45f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to ZizoColors.Obsidian.copy(alpha = 0.92f),
                        0.52f to ZizoColors.Obsidian.copy(alpha = 0.55f),
                        1f to ZizoColors.Obsidian.copy(alpha = 0.10f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 26.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "ZIZO CINÉMA",
                color = ZizoColors.ChampagneGold,
                fontFamily = ZizoFonts.Display,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.6.sp
            )
            Text(
                "L'écran vous appartient.",
                color = ZizoColors.ChampagneBright,
                fontFamily = ZizoFonts.Display,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.2.sp,
                maxLines = 1
            )
            Text(
                "Films, séries et direct en qualité cinéma, partout sur votre canapé.",
                color = ZizoColors.IvoryText.copy(alpha = 0.82f),
                fontFamily = ZizoFonts.Body,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("4K UHD", "LIVE TV", "SANS LIMITE").forEach { label ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ZizoColors.Obsidian.copy(alpha = 0.62f))
                            .border(1.dp, ZizoColors.ChampagneGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            label,
                            color = ZizoColors.ChampagneBright,
                            fontFamily = ZizoFonts.Display,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                    }
                }
            }
        }
        // Decorative art-deco corner arches
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp)
                .size(120.dp)
        ) {
            val center = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.5f)
            for (i in 0..3) {
                val r = size.minDimension * (0.28f + i * 0.17f)
                drawArc(
                    color = ZizoColors.ChampagneGold.copy(alpha = 0.36f - i * 0.07f),
                    startAngle = 130f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(center.x - r, center.y - r),
                    size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f)
                )
            }
        }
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
