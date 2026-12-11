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
    var backgroundIndex by remember {
        mutableIntStateOf(context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
            .getInt("background_index", 0).coerceIn(0, lili8kHomeBackgroundImages().lastIndex))
    }
    val backgrounds = remember { lili8kBackgroundPalettes() }
    LaunchedEffect(Unit) {
        delay(7000)
        intro = false
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            val nextIndex = (backgroundIndex + 1) % lili8kHomeBackgroundImages().size
            backgroundIndex = nextIndex
            context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
                .edit().putInt("background_index", nextIndex).apply()
        }
    }
    LaunchedEffect(selected) {
        if (selected == "HOME") {
            backgroundIndex = context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
                .getInt("background_index", backgroundIndex).coerceIn(0, lili8kHomeBackgroundImages().lastIndex)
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
            .background(Brush.linearGradient(backgrounds[backgroundIndex]))
    ) {
        AsyncImage(
            model = lili8kHomeBackgroundImages()[backgroundIndex % lili8kHomeBackgroundImages().size],
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.48f)
        )
        if (intro) {
            IntroCinemaScreen()
        } else if (selectedPlatform != null) {
            ChannelBrowserScreen(section = "FILMS", onBack = { selectedPlatform = null }, platformBrand = selectedPlatform)
        } else if (selected == "WORLD") {
            WorldDiscoveryScreen(onBack = { selected = "HOME" })
        } else if (selected == "ISLAM") {
            IslamicCenterScreen(onBack = { selected = "HOME" })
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
            ChannelBrowserScreen(section = selected, onBack = { selected = "HOME" })
        } else {
            Box(Modifier.fillMaxSize()) {
                AsyncImage(
                    model = lili8kHomeBackgroundImages()[backgroundIndex % lili8kHomeBackgroundImages().size],
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.94f)
                )
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                    0f to Color(0xF007101F), 0.42f to Color(0x9907101F),
                    0.72f to Color(0x3307101F), 1f to Color(0xB007101F)
                )))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    0f to Color(0x6607101F), 0.42f to Color.Transparent, 1f to Color(0xE607101F)
                )))
                Column(Modifier.fillMaxSize().padding(horizontal = 38.dp, vertical = 28.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.lili8k_logo_mark),
                            contentDescription = "LILI8K",
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "LILI8K",
                            color = SoftWhite,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 4.sp
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (networkConnected) "●" else "○",
                            color = if (networkConnected) BlueGlow else SoftWhite.copy(alpha = .55f),
                            fontSize = 10.sp
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            currentTime,
                            color = SoftWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(Modifier.width(16.dp))
                        Box(
                            Modifier.size(42.dp)
                                .background(Color.Black.copy(alpha = .28f), CircleShape)
                                .border(1.dp, SoftWhite.copy(alpha = .3f), CircleShape)
                                .clickable { selected = "SETTINGS" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Réglages", tint = SoftWhite, modifier = Modifier.size(20.dp))
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp)
                            .background(Color(0xAA07101F), RoundedCornerShape(16.dp))
                            .border(1.dp, Silver.copy(alpha = .22f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("LIVE TV", "FILMS", "SERIES", "KIDS", "SPORT", "REPLAY").forEach { item ->
                            val active = selected == item
                            val icon = when (item) {
                                "LIVE TV" -> Icons.Filled.LiveTv
                                "FILMS" -> Icons.Filled.Movie
                                "SERIES" -> Icons.Filled.Tv
                                "KIDS" -> Icons.Filled.ChildCare
                                "SPORT" -> Icons.Filled.SportsSoccer
                                else -> Icons.Filled.Replay
                            }
                            Column(
                                Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(11.dp))
                                    .clickable { selected = item }.padding(vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(icon, contentDescription = item,
                                    tint = if (active) BlueGlow else Silver.copy(alpha = .86f),
                                    modifier = Modifier.size(17.dp))
                                Text(
                                    when (item) { "LIVE TV" -> "LIVE"; "SERIES" -> "SÉRIES"; else -> item },
                                    color = if (active) BlueGlow else Silver.copy(alpha = .82f),
                                    fontSize = 8.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Column(
                        Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(22.dp)
                        ) {
                            Spacer(Modifier.height(24.dp))
                            Text("VOTRE UNIVERS CINÉMA", color = SoftWhite, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                            Text("Retrouvez vos plateformes et vos contenus au même endroit.", color = SoftWhite.copy(alpha = .78f), fontSize = 13.sp)
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LiliHomeFeatureCard(
                                    title = "LILI WORLD",
                                    subtitle = "TV • Films • Séries • Épisodes",
                                    eyebrow = "DIVERTISSEMENT",
                                    icon = Icons.Filled.MovieFilter,
                                    accent = Color(0xFF61A8FF),
                                    surface = Color(0xFF102746),
                                    onClick = { selected = "WORLD" },
                                    modifier = Modifier.weight(1f)
                                )
                                LiliHomeFeatureCard(
                                    title = "LILI ISLAM",
                                    subtitle = "Coran • Écoute • Adhkar • Prière",
                                    eyebrow = "ESPACE SPIRITUEL",
                                    icon = Icons.Filled.MenuBook,
                                    accent = Color(0xFFD8B978),
                                    surface = Color(0xFF193A35),
                                    onClick = { selected = "ISLAM" },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                "VOS PLATEFORMES",
                                color = SoftWhite.copy(alpha = .88f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            )
                            Row(
                                Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val platforms = listOf(
                                    "NETFLIX", "PRIME VIDEO", "DISNEY+", "MAX", "APPLE TV",
                                    "PARAMOUNT+", "HULU", "PEACOCK", "CRUNCHYROLL", "YOUTUBE", "OSN+", "CANAL+"
                                )
                                platforms.forEach { name ->
                                    var logoFailed by remember(name) { mutableStateOf(false) }
                                    var focused by remember(name) { mutableStateOf(false) }
                                    Box(
                                        Modifier.width(112.dp).height(62.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Color(0xD90B1422))
                                            .border(
                                                if (focused) 2.dp else 1.dp,
                                                if (focused) BlueGlow else SoftWhite.copy(alpha = .16f),
                                                RoundedCornerShape(13.dp)
                                            )
                                            .onFocusChanged { focused = it.isFocused }
                                            .focusable()
                                            .clickable { selectedPlatform = name },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!logoFailed) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(streamingLogoUrl(name))
                                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                                    .diskCachePolicy(CachePolicy.ENABLED)
                                                    .crossfade(true)
                                                    .build(),
                                                imageLoader = brandImageLoader,
                                                contentDescription = "$name logo",
                                                contentScale = ContentScale.Fit,
                                                onError = { logoFailed = true },
                                                modifier = Modifier.fillMaxWidth().height(42.dp).padding(horizontal = 10.dp)
                                            )
                                        } else {
                                            Text(
                                                name,
                                                color = streamingBrandColor(name),
                                                fontSize = if (name.length > 10) 10.sp else 13.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = .3.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            HomeContentRow(
                                title = "CHAÎNES EN DIRECT",
                                subtitle = "Chaînes réellement présentes dans votre abonnement",
                                section = "LIVE TV",
                                onOpen = { selected = "LIVE TV" }
                            )
                            HomeContentRow(
                                title = "FILMS DISPONIBLES",
                                subtitle = "Films réellement présents dans votre abonnement",
                                section = "FILMS",
                                onOpen = { selected = "FILMS" }
                            )
                            HomeContentRow(
                                title = "SÉRIES DISPONIBLES",
                                subtitle = "Séries réellement présentes dans votre abonnement",
                                section = "SERIES",
                                onOpen = { selected = "SERIES" }
                            )
                            HomeContentRow(
                                title = "SPORT EN DIRECT",
                                subtitle = "Chaînes sportives détectées dans votre abonnement",
                                section = "SPORT",
                                onOpen = { selected = "SPORT" }
                            )
                            HomeContentRow(
                                title = "ESPACE JEUNESSE",
                                subtitle = "Chaînes jeunesse détectées dans votre abonnement",
                                section = "KIDS",
                                onOpen = { selected = "KIDS" }
                            )
                            Text(
                                "DOCUMENTAIRES  ·  NATURE, HISTOIRE, SCIENCES, ESPACE",
                                color = BlueGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { selected = "DOCUMENTAIRES" }.padding(vertical = 8.dp)
                            )
                            Text(
                                "DOCUMENTAIRES SPORT  ·  JOUEURS, CLUBS, COMPÉTITIONS",
                                color = BlueGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { selected = "DOCUMENTAIRES SPORT" }.padding(vertical = 8.dp)
                            )
                            Spacer(Modifier.height(24.dp))
                        }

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
                Text(subtitle, color = SoftWhite.copy(alpha = .62f), fontSize = 10.sp)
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
        hasMobileData = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    )
}


internal fun isUsableInternetConnection(
    hasInternetCapability: Boolean,
    isValidated: Boolean,
    hasWifi: Boolean,
    hasEthernet: Boolean,
    hasMobileData: Boolean = false
): Boolean = hasInternetCapability && isValidated &&
    isSupportedNetworkConnected(hasWifi, hasEthernet, hasMobileData)


internal fun isSupportedNetworkConnected(
    hasWifi: Boolean,
    hasEthernet: Boolean,
    hasMobileData: Boolean = false
): Boolean = hasWifi || hasEthernet || hasMobileData


/** Free-to-use Unsplash photo URLs; existing palettes remain as the offline fallback. */
internal fun lili8kHomeBackgroundImages(): List<String> = listOf(
    "https://images.unsplash.com/photo-1469474968028-56623f02e42e?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1472396961693-142e6e269027?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1448375240586-882707db888b?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1473448912268-2022ce9509d8?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1490750967868-88aa4486c946?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1530789253388-582c481c54b0?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1473116763249-2faaef81ccda?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1482192596544-9eb780fc7f66?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1497250681960-ef046c08a56e?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1441974231531-c6227db76b6e?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1519681393784-d120267933ba?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1519608487953-e999c86e7455?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1475924156734-496f6cac6ec1?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1472214103451-9374bd1c798e?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1534447677768-be436bb09401?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1534081333815-ae5019106622?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1477346611705-65d1883cee1e?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1485470733090-0aae1788d5af?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1500534314209-a25ddb2bd429?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1500534623283-312aade485b7?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1493246507139-91e8fad9978e?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1518005020951-eccb494ad742?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1480714378408-67cf0d13bc1b?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1519501025264-65ba15a82390?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1511818966892-d7d671e672a2?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1497366754035-f200968a6e72?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1497366811353-6870744d04b2?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1497366216548-37526070297c?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1523712999610-f77fbcfc3843?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1465146344425-f00d5f5c8f07?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1483728642387-6c3bdd6c93e5?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1497436072909-60f36e1d4b1c?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1518837695005-2083093ee35b?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1501785888041-af3ef285b470?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1470770841072-f978cf4d019e?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1470252649378-9c29740c9fa8?auto=format&fit=crop&fm=jpg&q=85&w=2400",
    "https://images.unsplash.com/photo-1511497584788-876760111969?auto=format&fit=crop&fm=jpg&q=85&w=2400"
)

/** Color palettes follow the wallpaper catalogue so every saved index remains safe. */
internal fun lili8kBackgroundPalettes(): List<List<Color>> {
    return (0 until lili8kHomeBackgroundImages().size).map { index ->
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
