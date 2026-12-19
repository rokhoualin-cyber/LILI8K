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
        val savedIndex = context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
            .getInt("background_index", 0)
        backgroundIndex = savedIndex.mod(if (backgroundImages.isEmpty()) backgrounds.size else backgroundImages.size)
    }
    LaunchedEffect(Unit) {
        delay(7000)
        intro = false
    }
    LaunchedEffect(backgroundImages) {
        while (true) {
            delay(60_000)
            val cycleSize = if (backgroundImages.isEmpty()) backgrounds.size else backgroundImages.size
            val nextIndex = (backgroundIndex + 1) % cycleSize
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
        } else if (selected == "LILI AI") {
            LiliSmartAssistantScreen(onBack = { selected = "HOME" }, onNavigate = { destination, contentQuery ->
                pendingBrowserQuery = contentQuery
                selected = destination
            })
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
    var focusedItem by remember { mutableStateOf("LIVE TV") }
    var showAllSections by remember { mutableStateOf(true) }
    val focusTransition = rememberInfiniteTransition(label = "lili-focus")
    val goldRotation by focusTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(2400, easing = LinearEasing)),
        label = "gold-focus-rotation"
    )
    val platforms = listOf("NETFLIX", "PRIME VIDEO", "DISNEY+", "MAX", "APPLE TV", "PARAMOUNT+", "HULU", "PEACOCK", "CRUNCHYROLL", "YOUTUBE", "OSN+", "CANAL+")
    val sections = listOf(
        "LIVE TV" to "DIRECT", "FILMS" to "CINÉMA", "SERIES" to "SÉRIES",
        "SPORT" to "SPORT", "REPLAY" to "REPLAY", "KIDS" to "ENFANTS",
        "WORLD" to "LILI WORLD", "ISLAM" to "LILI ISLAMIC",
        "DOCS" to "DOCUMENTAIRES", "CULTURE" to "CULTURE",
        "LIVRES" to "LIVRES", "MUSIQUE" to "MUSIQUE",
        "ACTUS" to "ACTUALITÉS", "JEUX" to "JEUX & QUIZ",
        "FAMILLE" to "ESPACE FAMILLE", "LILI AI" to "LILI AI",
        "SETTINGS" to "ABONNEMENTS & RÉGLAGES"
    )
    Box(Modifier.fillMaxSize().background(Color(0xFF06142B))) {
        Box(Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(Color(0xFF100D20), Color(0xFF30204D), Color(0xFF102A2B), Color(0xFF071B22)))
        ))
        Box(Modifier.fillMaxWidth().fillMaxHeight(.58f).align(Alignment.TopEnd)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x553E8FFF), Color(0x223F6CA8)))))
        Row(Modifier.fillMaxSize().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(
                Modifier.width(188.dp).fillMaxHeight()
                    .background(Color(0xE6101728), RoundedCornerShape(25.dp))
                    .border(1.dp, Color(0x668E79C9), RoundedCornerShape(25.dp))
                    .padding(horizontal = 13.dp, vertical = 15.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painter = painterResource(id = R.drawable.lili8k_logo_mark),
                        contentDescription = "LILI8K", modifier = Modifier.size(43.dp))
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text("LILI 8K", color = Color(0xFFFFD982), fontSize = 18.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                        Text("SMART ENTERTAINMENT", color = Color(0xFFB8D7FF),
                            fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text("EXPLORER", color = Color(0xFF9ABBEA), fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    sections.take(if (showAllSections) sections.size else 8).forEach { (key, label) ->
                        val active = focusedItem == key
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                                .background(if (active) Brush.horizontalGradient(listOf(Color(0xFF6848A8), Color(0xFF244A45))) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                                .border(if (active) 1.5.dp else 1.dp,
                                    if (active) Color(0xFFFFD982) else Color.Transparent, RoundedCornerShape(13.dp))
                                .drawBehind {
                                    if (active) rotate(goldRotation) {
                                        drawRoundRect(
                                            brush = Brush.sweepGradient(listOf(Color.Transparent, Color(0xFFFFD36D), Color(0xFFFFF2C2), Color(0xFFD39A32), Color.Transparent)),
                                            style = Stroke(width = 3.dp.toPx()),
                                            cornerRadius = CornerRadius(13.dp.toPx())
                                        )
                                    }
                                }
                                .onFocusChanged { if (it.isFocused) focusedItem = key }
                                .focusable().clickable { onSelectSection(key) }
                                .padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = if (active) Color.White else Color(0xFFC8D7EC),
                                fontSize = 10.sp, fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1)
                        }
                    }
                    Text(if (showAllSections) "− MENU ESSENTIEL" else "+ TOUTES LES RUBRIQUES",
                        color = Color(0xFF9FCBFF), fontSize = 9.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().clickable { showAllSections = !showAllSections }
                            .padding(10.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape)
                        .background(if (networkConnected) Color(0xFF53D6A0) else Color(0xFFFFB45C)))
                    Spacer(Modifier.width(8.dp))
                    Text(if (networkConnected) "CONNECTÉ" else "HORS LIGNE",
                        color = Color(0xFFB9C9DF), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text(currentTime, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
            }

            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("VOTRE MONDE. VOTRE PROGRAMME.", color = Color(0xFFB8D5F8),
                            fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Text("BIENVENUE DANS LILI8K", color = Color.White, fontSize = 20.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("✦  8K SMART EXPERIENCE", color = Color(0xFFFFD982),
                        fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }

                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.weight(1.75f).fillMaxHeight().clip(RoundedCornerShape(28.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF563B83), Color(0xFF264C50), Color(0xFF172B38), Color(0xFF39264E))))
                        .border(1.dp, Color(0x88A8CEFF), RoundedCornerShape(28.dp))
                        .clickable { onSelectSection("FILMS") }) {
                        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                            listOf(Color(0xAA07152D), Color(0x330A1B37), Color(0x110A1B37)))))
                        Text("8K", Modifier.align(Alignment.CenterEnd).padding(end = 24.dp),
                            color = Color.White.copy(alpha = .08f), fontSize = 116.sp, fontWeight = FontWeight.Black)
                        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.72f).padding(start = 28.dp, top = 18.dp, bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("LILI ORIGINAL", color = Color(0xFFFFD982), fontSize = 10.sp,
                                fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                            Text("LE GRAND\nÉCRAN CHEZ VOUS", color = Color.White,
                                fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black)
                            Text("Films, séries, sport et découvertes réunis dans une expérience conçue pour votre téléviseur.",
                                color = Color(0xFFD8E7FB), fontSize = 12.sp, lineHeight = 17.sp)
                            Row(Modifier.clip(RoundedCornerShape(30.dp))
                                .background(Color(0xFFFFD982)).clickable { onSelectSection("FILMS") }
                                .padding(horizontal = 18.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text("EXPLORER LE CINÉMA  ›", color = Color(0xFF14294A),
                                    fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        Text("UNE EXPÉRIENCE SANS LIMITES", Modifier.align(Alignment.BottomStart).padding(20.dp),
                            color = Color(0xFFB7D5F9), fontSize = 8.sp, letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold)
                    }

                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1.15f).fillMaxWidth().clip(RoundedCornerShape(25.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF63469B), Color(0xFF1E4546))))
                            .border(1.dp, Color(0x887FB8FF), RoundedCornerShape(25.dp))
                            .clickable { onSelectSection("LILI AI") }.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("✦ LILI AI", color = Color(0xFFFFDF9B), fontSize = 13.sp,
                                fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                            Text("Votre assistant\nintelligent", color = Color.White,
                                fontSize = 21.sp, lineHeight = 24.sp, fontWeight = FontWeight.Black)
                            Text("Parlez-lui en arabe, darija ou français. Aide, recherche et diagnostic.",
                                color = Color(0xFFD5E5F8), fontSize = 10.sp, lineHeight = 14.sp)
                            Spacer(Modifier.weight(1f))
                            Text("OUVRIR LILI AI  ›", color = Color(0xFFFFDF9B),
                                fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                        Column(Modifier.weight(.85f).fillMaxWidth().clip(RoundedCornerShape(25.dp))
                            .background(Color(0xCC152B2D))
                            .border(1.dp, Color(0x557FB8FF), RoundedCornerShape(25.dp))
                            .clickable { onSelectSection("LIVE TV") }.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("●  EN DIRECT", color = Color(0xFF6EE0B2), fontSize = 10.sp,
                                fontWeight = FontWeight.Bold)
                            Text("Vos chaînes TV", color = Color.White, fontSize = 18.sp,
                                fontWeight = FontWeight.Black)
                            Text("Retrouvez vos bouquets en un accès rapide.",
                                color = Color(0xFFBDCEE4), fontSize = 10.sp)
                            Spacer(Modifier.weight(1f))
                            Text("ACCÉDER AU DIRECT  ›", color = Color(0xFF9FCBFF),
                                fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("VOS UNIVERS", color = Color.White, fontSize = 11.sp,
                            fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Spacer(Modifier.width(10.dp))
                        Text("Accès direct à vos rubriques", color = Color(0xFF9FB8D8), fontSize = 9.sp)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        items(sections) { (key, label) ->
                            Box(Modifier.clip(RoundedCornerShape(13.dp))
                                .background(Color(0x66345A89))
                                .border(1.dp, Color(0x557EACE4), RoundedCornerShape(13.dp))
                                .clickable { onSelectSection(key) }
                                .padding(horizontal = 15.dp, vertical = 11.dp)) {
                                Text(label, color = Color(0xFFE5EEFA), fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("PLATEFORMES", color = Color.White, fontSize = 10.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        items(platforms) { platform ->
                            Box(Modifier.width(91.dp).height(43.dp).clip(RoundedCornerShape(12.dp))
                                .background(Color(0x88304769))
                                .border(1.dp, Color(0x337FB8FF), RoundedCornerShape(12.dp))
                                .clickable { onSelectPlatform(platform) },
                                contentAlignment = Alignment.Center) {
                                AsyncImage(model = streamingLogoUrl(platform), contentDescription = platform,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(35.dp).padding(7.dp))
                            }
                        }
                    }
                }
                HomeContentRow(title = "À REPRENDRE & À DÉCOUVRIR",
                    subtitle = "Une sélection issue de vos catalogues", section = "FILMS",
                    onOpen = { onSelectSection("FILMS") })
                HomeContentRow(title = "LES NOUVEAUTÉS SÉRIES", subtitle = "",
                    section = "SERIES", onOpen = { onSelectSection("SERIES") })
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
    // Eight low-contrast cinematic palettes alternate amethyst, emerald and midnight tones.
    val palettes = listOf(
        listOf(Color(0xFF100D20), Color(0xFF382653)),
        listOf(Color(0xFF071B1B), Color(0xFF245247)),
        listOf(Color(0xFF171126), Color(0xFF49356B)),
        listOf(Color(0xFF0B2025), Color(0xFF315C54)),
        listOf(Color(0xFF1C1225), Color(0xFF583A61)),
        listOf(Color(0xFF0C1B20), Color(0xFF285044)),
        listOf(Color(0xFF151329), Color(0xFF3D376E)),
        listOf(Color(0xFF0A2020), Color(0xFF37634F))
    )
    return palettes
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
