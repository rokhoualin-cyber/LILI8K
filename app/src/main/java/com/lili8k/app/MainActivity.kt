package com.lili8k.app

import android.os.Bundle
import android.content.Context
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Night = Color(0xFF07101F)
private val RoyalBlue = Color(0xFF2864D8)
private val BlueGlow = Color(0xFF4B8DFF)
private val Silver = Color(0xFFC7D0DC)
private val SoftWhite = Color(0xFFF1F5FA)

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
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            networkConnected = isNetworkConnected(context)
            delay(10_000)
        }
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
                            Text(
                                "✦  LILI8K WORLD  ·  DÉCOUVRIR",
                                color = BlueGlow,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                                modifier = Modifier.clickable { selected = "WORLD" }.padding(vertical = 5.dp)
                            )
                            Row(
                                Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val platforms = listOf(
                                    "NETFLIX", "PRIME VIDEO", "DISNEY+", "MAX", "APPLE TV",
                                    "PARAMOUNT+", "HULU", "PEACOCK", "CRUNCHYROLL", "YOUTUBE"
                                )
                                platforms.forEach { name ->
                                    val brandColor = streamingBrandColor(name)
                                    Box(
                                        Modifier.width(62.dp).height(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xAA07101F))
                                            .border(1.dp, Silver.copy(alpha = .18f), RoundedCornerShape(10.dp))
                                            .clickable { selectedPlatform = name },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(streamingLogoUrl(name))
                                                .memoryCachePolicy(CachePolicy.ENABLED)
                                                .diskCachePolicy(CachePolicy.ENABLED)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = "$name logo",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(width = 42.dp, height = 28.dp)
                                        )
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

private fun streamingLogoWordmark(name: String): String = when (name) {
    "NETFLIX" -> "N"
    "PRIME VIDEO" -> "prime"
    "DISNEY+" -> "Disney+"
    "MAX" -> "max"
    "APPLE TV" -> "tv"
    "PARAMOUNT+" -> "P+"
    "HULU" -> "hulu"
    "PEACOCK" -> "peacock"
    "CRUNCHYROLL" -> "CR"
    "YOUTUBE" -> "▶"
    else -> name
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
    else -> Color(0xFFFF3030)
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
    "https://images.unsplash.com/photo-1761344580244-767bc4e2e8c8?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1769755031467-1553dd467c9e?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1761502479994-3a5e07ec243e?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1751256088683-f97151341fe9?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1786892898954-190756624b5c?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1755445477650-a362f70cc718?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1593070103741-4d64f9bfa869?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1726089121009-1aa9eafbfcd0?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1587065324113-40b9611a50fb?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1600712221598-c643d85dff3b?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1714273709859-fb5613b0aaa7?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1506452305024-9d3f02d1c9b5?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1562060416-bdddc2165dd2?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1493540447904-49763eecf55f?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1655188940017-fd501b48ee12?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1594886801338-b81548345f77?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1643653186431-1e7b4c6ef7b5?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1696825387433-b0885473b519?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1544900961-5d1924f3b3aa?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1722219471633-29dd73e84019?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1792152015624-b1e594143c46?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1521534282958-93bd18297354?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1444678800462-d8f669c4d5bf?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1512778595306-cd1a150f561c?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1778663424947-04829a7d5a1f?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1778704904143-23ee6279096a?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1768409233425-c5b6efec4eaf?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1547981585-dabe84fa6282?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1747277832101-bdba36d527b0?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1756747646179-d5652667914e?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1771885124792-119a9daa556b?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1758220824544-08877c5a774b?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1604423477447-70dd36d47c61?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1774342814458-0d82cca937b9?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1757997900698-946eaaa84e4c?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1480585185531-5cd1470d9a95?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1769981510180-7af78bfa1b55?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1783086558478-3e806c342c2b?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1778468404764-934671b9b23b?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1772090131833-f7db87feab28?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1661630804516-10393c1bb0a8?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1782672357077-bb3b4e7cde9e?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1650435331422-7a806b2b02c6?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1593887607281-9b2a5e1e1e12?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1671909014682-00ece1c2913f?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1728970381470-21d81c2b05b1?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1773979305737-d5d532f188a9?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1771450092348-5f33e2cc2963?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1782000274363-a720a9d1f42a?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1776361984994-089a9df800f6?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1661108506888-6b10948dcd9e?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1656151264025-b25c00ee4995?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1682191077970-17aa348f4d50?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1780046619977-0f88ec0978dd?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1747746204490-b7f7b764e359?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1745437723178-5f9993bc5249?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1724215378140-88447b08f3b9?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1776698704755-e84d48ce05a5?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1737074434131-73167e5fbcad?auto=format&fit=crop&fm=jpg&q=60&w=2400",
    "https://images.unsplash.com/photo-1776663124744-3206a165692f?auto=format&fit=crop&fm=jpg&q=60&w=2400"
)

/** Color palettes are a visual fallback only; they are not counted as photographic wallpapers. */
internal fun lili8kBackgroundPalettes(): List<List<Color>> {
    return (0 until 60).map { index ->
        val shift = (index % 5) * 2
        val deep = android.graphics.Color.HSVToColor(floatArrayOf(218f + shift, 0.76f, 0.12f + shift / 100f))
        val glow = android.graphics.Color.HSVToColor(floatArrayOf(211f + shift, 0.62f, 0.28f + shift / 100f))
        listOf(Color(deep), Color(glow))
    }
}
