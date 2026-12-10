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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Night = Color(0xFF090914)
private val Purple = Color(0xFF8B5CF6)
private val Green = Color(0xFF45E0A2)
private val SoftWhite = Color(0xFFF4F1FF)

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
    var showExitConfirmation by remember { mutableStateOf(false) }
    var intro by remember { mutableStateOf(true) }
    BackHandler(enabled = !intro) {
        if (selected != "HOME") selected = "HOME" else showExitConfirmation = true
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
            backgroundIndex = (backgroundIndex + 1) % lili8kHomeBackgroundImages().size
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
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(painter = painterResource(id = R.drawable.lili8k_logo_mark), contentDescription = "LILI8K", modifier = Modifier.size(112.dp))
                Spacer(Modifier.height(14.dp))
                Text("LILI8K", color = SoftWhite, fontSize = 38.sp, fontWeight = FontWeight.Black, letterSpacing = 6.sp)
                Text("YOUR CINEMA WORLD", color = SoftWhite.copy(alpha = .72f), fontSize = 11.sp, letterSpacing = 3.sp)
            }
        } else if (selected == "SETTINGS") {
            SubscriptionScreen(onBack = { selected = "HOME" })
        } else if (selected in listOf("LIVE TV", "FILMS", "SERIES", "KIDS", "SPORT", "REPLAY")) {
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
                    0f to Color(0xF0090914), 0.42f to Color(0x99090914),
                    0.72f to Color(0x33090914), 1f to Color(0xB0090914)
                )))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    0f to Color(0x66090914), 0.42f to Color.Transparent, 1f to Color(0xE6090914)
                )))
                Column(Modifier.fillMaxSize().padding(start = 42.dp, end = 42.dp, top = 30.dp, bottom = 30.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Image(painter = painterResource(id = R.drawable.lili8k_logo_mark), contentDescription = "LILI8K", modifier = Modifier.size(48.dp))
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text("LILI8K", color = SoftWhite, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                            Text("CINÉMA  •  LIVE  •  SÉRIES", color = Green, fontSize = 8.sp, letterSpacing = 2.1.sp)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.background(Color.Black.copy(alpha = .28f), RoundedCornerShape(30.dp))
                                .border(1.dp, SoftWhite.copy(alpha = .18f), RoundedCornerShape(30.dp))
                                .padding(horizontal = 17.dp, vertical = 10.dp)
                        ) {
                            Text(if (networkConnected) "●" else "○", color = if (networkConnected) Green else SoftWhite.copy(alpha = .65f), fontSize = 9.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(currentTime, color = SoftWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f).padding(bottom = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.width(34.dp).height(2.dp).background(Green))
                                Spacer(Modifier.width(10.dp))
                                Text("VOTRE UNIVERS DE DIVERTISSEMENT", color = Green, fontSize = 9.sp, letterSpacing = 2.5.sp)
                            }
                            Spacer(Modifier.height(15.dp))
                            Text("LE GRAND\nSPECTACLE.", color = SoftWhite, fontSize = 42.sp, lineHeight = 45.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                            Spacer(Modifier.height(10.dp))
                            Text("Tout ce que vous aimez. Au même endroit.", color = SoftWhite.copy(alpha = .78f), fontSize = 12.sp)
                            Spacer(Modifier.height(24.dp))
                            Text("DÉCOUVRIR  →", color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                                modifier = Modifier.clickable { selected = "LIVE TV" }.border(1.dp, Green.copy(alpha = .65f), RoundedCornerShape(30.dp)).padding(horizontal = 19.dp, vertical = 12.dp))
                        }
                        Column(Modifier.width(190.dp).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf("LIVE TV", "FILMS", "SERIES", "KIDS", "SPORT", "REPLAY").forEachIndexed { index, item ->
                                val active = selected == item
                                Row(
                                    Modifier.fillMaxWidth()
                                        .then(if (active) Modifier.background(Color.White.copy(alpha = .13f), RoundedCornerShape(10.dp))
                                            .border(1.dp, Green.copy(alpha = .8f), RoundedCornerShape(10.dp)) else Modifier)
                                        .clickable { selected = item }.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("0" + (index + 1).toString(), color = if (active) Green else SoftWhite.copy(alpha = .38f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(12.dp))
                                    Text(item, color = if (active) SoftWhite else SoftWhite.copy(alpha = .82f), fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, letterSpacing = 1.2.sp)
                                    if (active) { Spacer(Modifier.weight(1f)); Text("›", color = Green, fontSize = 18.sp) }
                                }
                            }
                            Text("RÉGLAGES", color = SoftWhite.copy(alpha = .58f), fontSize = 9.sp, letterSpacing = 1.5.sp,
                                modifier = Modifier.align(Alignment.End).clickable { selected = "SETTINGS" }.padding(top = 8.dp, end = 12.dp))
                        }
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
    return isSupportedNetworkConnected(
        hasWifi = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
        hasEthernet = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    )
}


internal fun isSupportedNetworkConnected(hasWifi: Boolean, hasEthernet: Boolean): Boolean =
    hasWifi || hasEthernet


/** Free-to-use Unsplash photo URLs; existing palettes remain as the offline fallback. */
internal fun lili8kHomeBackgroundImages(): List<String> = listOf(
    "https://images.unsplash.com/photo-1761344580244-767bc4e2e8c8?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1769755031467-1553dd467c9e?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1761502479994-3a5e07ec243e?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1751256088683-f97151341fe9?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1786892898954-190756624b5c?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400",
    "https://images.unsplash.com/photo-1755445477650-a362f70cc718?auto=format&fit=crop&fm=jpg&ixlib=rb-4.1.0&q=60&w=2400"
)

/** 60 distinct full-screen color treatments remain as the offline fallback. */
internal fun lili8kBackgroundPalettes(): List<List<Color>> {
    val cinematicHues = listOf(
        258f, 276f, 292f, 310f, 330f, 345f, 8f, 22f, 34f, 45f,
        58f, 72f, 92f, 112f, 132f, 150f, 168f, 184f, 198f, 212f,
        226f, 238f, 248f, 266f, 284f, 302f, 320f, 338f, 356f, 16f,
        28f, 40f, 52f, 66f, 84f, 102f, 122f, 142f, 160f, 176f,
        192f, 206f, 220f, 234f, 246f, 270f, 288f, 306f, 324f, 342f,
        4f, 20f, 36f, 56f, 78f, 98f, 118f, 138f, 158f, 178f
    )
    return cinematicHues.mapIndexed { index, hue ->
        val variation = (index % 3) * 5f
        val deep = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.72f, 0.19f + variation / 100f))
        val glow = android.graphics.Color.HSVToColor(floatArrayOf((hue + 34f) % 360f, 0.78f, 0.34f + variation / 100f))
        listOf(Color(deep), Color(glow))
    }
}
