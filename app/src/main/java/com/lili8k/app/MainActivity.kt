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
            .getInt("background_index", 0).coerceIn(0, 59))
    }
    val backgrounds = remember { lili8kBackgroundPalettes() }
    LaunchedEffect(Unit) {
        delay(7000)
        intro = false
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            backgroundIndex = (backgroundIndex + 1) % backgrounds.size
        }
    }
    LaunchedEffect(selected) {
        if (selected == "HOME") {
            backgroundIndex = context.getSharedPreferences("lili8k_appearance", Context.MODE_PRIVATE)
                .getInt("background_index", backgroundIndex).coerceIn(0, backgrounds.lastIndex)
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
        if (intro) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("LILI", color = SoftWhite, fontSize = 42.sp, fontWeight = FontWeight.Black, letterSpacing = 8.sp)
                Text("8K", color = Green, fontSize = 48.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
                Text("YOUR CINEMA WORLD", color = SoftWhite.copy(alpha = .72f), fontSize = 11.sp, letterSpacing = 3.sp)
            }
        } else if (selected == "SETTINGS") {
            SubscriptionScreen(onBack = { selected = "HOME" })
        } else if (selected in listOf("LIVE TV", "FILMS", "SERIES", "KIDS", "SPORT", "REPLAY")) {
            ChannelBrowserScreen(section = selected, onBack = { selected = "HOME" })
        } else {
            Row(Modifier.fillMaxSize().padding(start = 30.dp, end = 24.dp, top = 20.dp, bottom = 18.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("LILI8K", color = SoftWhite, fontSize = 27.sp,
                                fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                            Text("CINEMA  •  LIVE  •  ENTERTAINMENT", color = Green,
                                fontSize = 9.sp, letterSpacing = 1.7.sp)
                        }
                        Text(
                            (if (networkConnected) "● CONNECTÉ" else "○ HORS LIGNE") + "     $currentTime",
                            color = if (networkConnected) Green else SoftWhite.copy(alpha = .72f),
                            fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(42.dp))
                    Text("BIENVENUE DANS", color = SoftWhite.copy(alpha = .7f),
                        fontSize = 12.sp, letterSpacing = 3.sp)
                    Text("VOTRE UNIVERS", color = SoftWhite, fontSize = 35.sp,
                        fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Text("CINÉMA & TÉLÉVISION", color = Green, fontSize = 21.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Retrouvez vos chaînes en direct, vos films et vos séries au même endroit.",
                        color = SoftWhite.copy(alpha = .82f), fontSize = 13.sp,
                        lineHeight = 20.sp, modifier = Modifier.widthIn(max = 430.dp)
                    )
                    Spacer(Modifier.height(22.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "▶  REGARDER EN DIRECT",
                            color = Night, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.background(Green, RoundedCornerShape(7.dp))
                                .clickable { selected = "LIVE TV" }
                                .padding(horizontal = 18.dp, vertical = 13.dp)
                        )
                        Text(
                            "＋  ABONNEMENTS",
                            color = SoftWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.border(1.dp, SoftWhite.copy(alpha = .55f), RoundedCornerShape(7.dp))
                                .clickable { selected = "SETTINGS" }
                                .padding(horizontal = 18.dp, vertical = 13.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text("À DÉCOUVRIR", color = SoftWhite, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(listOf(
                            "NOUVEAUTÉS" to "Les derniers ajouts",
                            "FILMS POPULAIRES" to "À voir maintenant",
                            "SÉRIES" to "Vos épisodes préférés",
                            "SPORT EN DIRECT" to "Toute l’action"
                        )) { item ->
                            Column(
                                Modifier.width(176.dp).height(82.dp)
                                    .background(
                                        Brush.linearGradient(listOf(Purple.copy(alpha = .42f), Green.copy(alpha = .18f))),
                                        RoundedCornerShape(9.dp)
                                    )
                                    .border(1.dp, SoftWhite.copy(alpha = .13f), RoundedCornerShape(9.dp))
                                    .clickable {
                                        selected = when (item.first) {
                                            "FILMS POPULAIRES" -> "FILMS"
                                            "SÉRIES" -> "SERIES"
                                            "SPORT EN DIRECT" -> "SPORT"
                                            else -> "LIVE TV"
                                        }
                                    }
                                    .padding(13.dp),
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(item.first, color = SoftWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text(item.second, color = SoftWhite.copy(alpha = .7f), fontSize = 9.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.width(28.dp))
                Column(
                    Modifier.width(112.dp).fillMaxHeight()
                        .background(Color(0x44090818), RoundedCornerShape(16.dp))
                        .padding(horizontal = 9.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    sections.filter { it != "HOME" }.forEach { item ->
                        val active = selected == item
                        Text(
                            item,
                            color = if (active) Green else SoftWhite.copy(alpha = .82f),
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.fillMaxWidth()
                                .background(if (active) Purple.copy(alpha = .24f) else Color.Transparent, RoundedCornerShape(7.dp))
                                .border(if (active) 1.dp else 0.dp,
                                    if (active) Green.copy(alpha = .7f) else Color.Transparent,
                                    RoundedCornerShape(7.dp))
                                .clickable { selected = item }
                                .padding(vertical = 12.dp, horizontal = 5.dp)
                        )
                        Spacer(Modifier.height(5.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "RÉGLAGES",
                        color = SoftWhite.copy(alpha = .68f), fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                            .clickable { selected = "SETTINGS" }
                            .padding(vertical = 12.dp, horizontal = 5.dp)
                    )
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


/** 60 distinct full-screen cinematic color treatments; the home background advances every minute. */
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
