package com.lili8k.app

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val IslamBg = Color(0xFFF5F1E8)
private val IslamInk = Color(0xFF24372F)
private val IslamGreen = Color(0xFF28634C)
private val IslamGold = Color(0xFFB58A45)

private data class QuranSurah(val number: Int, val name: String, val englishName: String, val verses: Int)
private data class QuranAyah(val number: Int, val text: String)
internal data class PrayerTime(val name: String, val time: String)
private data class DuaAudioTrack(val title: String, val reader: String, val url: String, val sourceUrl: String)

@Composable
fun IslamicCenterScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val tabs = listOf("المصحف", "الاستماع", "الصلاة", "رمضان", "الأذكار", "الدعاء والرقية", "الكتب")
    var tab by remember { mutableStateOf(tabs.first()) }
    var surahs by remember { mutableStateOf<List<QuranSurah>>(emptyList()) }
    var selectedSurah by remember { mutableIntStateOf(1) }
    var ayahs by remember { mutableStateOf<List<QuranAyah>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var city by remember { mutableStateOf(context.getSharedPreferences("lili8k_prayer_preferences", android.content.Context.MODE_PRIVATE).getString("city", "Skikda") ?: "Skikda") }
    var prayerTimes by remember { mutableStateOf<List<PrayerTime>>(emptyList()) }
    var prayerLoading by remember { mutableStateOf(false) }
    var prayerError by remember { mutableStateOf<String?>(null) }
    var prayerAlarmEnabled by remember { mutableStateOf(PrayerAlarmScheduler.prayers.associate { it.id to PrayerAlarmScheduler.isEnabled(context, it.id) }) }
    var playing by remember { mutableStateOf(false) }
    var audioBuffering by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var reciterIndex by remember { mutableIntStateOf(0) }
    var selectedDuaAudio by remember { mutableIntStateOf(-1) }
    val reciters = listOf(
        "ar.alafasy" to "مشاري العفاسي",
        "ar.husary" to "محمود خليل الحصري",
        "ar.minshawi" to "محمد صديق المنشاوي",
        "ar.sudais" to "عبدالرحمن السديس",
        "ar.shuraim" to "سعود الشريم",
        "ar.abdulbasit" to "عبد الباسط عبد الصمد",
        "ar.ajamy" to "أحمد العجمي",
        "ar.hudhaify" to "علي الحذيفي",
        "ar.mahermuaiqly" to "ماهر المعيقلي"
    )

    val player = remember {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36 LILI8K")
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(mapOf("Accept" to "audio/mpeg,audio/*;q=0.9,*/*;q=0.8"))
        val mediaSourceFactory = DefaultMediaSourceFactory(DefaultDataSource.Factory(context, httpFactory))
        ExoPlayer.Builder(context).setMediaSourceFactory(mediaSourceFactory).build()
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                if (isPlaying) playbackError = null
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                audioBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED) playing = false
            }
            override fun onPlayerError(error: PlaybackException) {
                playing = false
                audioBuffering = false
                playbackError = "تعذّر تشغيل هذا التسجيل. تحقق من الإنترنت أو جرّب قارئًا أو تسجيلاً آخر."
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(Unit) {
        loading = true
        try {
            surahs = withContext(Dispatchers.IO) { loadSurahIndex() }
        } catch (e: Exception) {
            error = "تعذر تحميل فهرس السور. تحقق من اتصال الإنترنت ثم أعد المحاولة."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(selectedSurah, tab) {
        if (tab == "المصحف") {
            loading = true
            error = null
            try {
                ayahs = withContext(Dispatchers.IO) { loadSurahAyahs(selectedSurah) }
            } catch (e: Exception) {
                error = "تعذر تحميل السورة. حاول مرة أخرى عند توفر الإنترنت."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(tab, city, prayerLoading) {
        if (tab == "رمضان" && prayerLoading && city.isNotBlank()) {
            prayerLoading = true
            prayerError = null
            try {
                prayerTimes = withContext(Dispatchers.IO) { loadPrayerTimes(city.trim()) }
            } catch (e: Exception) {
                prayerError = "تعذر تحميل مواقيت الإمساك والإفطار. تحقق من المدينة والإنترنت."
            } finally {
                prayerLoading = false
            }
        }
    }

    fun playSelectedSurah() {
        playbackError = null
        audioBuffering = true
        val surahName = surahs.firstOrNull { it.number == selectedSurah }?.name ?: "السورة $selectedSurah"
        val media = MediaItem.Builder()
            .setUri("https://cdn.islamic.network/quran/audio-surah/128/${reciters[reciterIndex].first}/$selectedSurah.mp3")
            .setMediaMetadata(MediaMetadata.Builder().setTitle(surahName).setArtist(reciters[reciterIndex].second).build())
            .build()
        player.setMediaItem(media)
        player.prepare()
        player.play()
    }

    fun playDuaTrack(track: DuaAudioTrack, index: Int) {
        playbackError = null
        audioBuffering = true
        val media = MediaItem.Builder()
            .setUri(track.url)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(track.title).setArtist(track.reader).build())
            .build()
        player.setMediaItem(media)
        player.prepare()
        player.play()
        selectedDuaAudio = index
    }

    Column(
        Modifier.fillMaxSize().background(
            androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(Color(0xFFF4F1E8), Color(0xFFE8EDE5), Color(0xFFF7F4EC))
            )
        ).drawBehind {
            // Subtle eight-point arabesque geometry: decorative, never competing with text.
            val step = 58.dp.toPx()
            val motif = Color(0xFF28634C).copy(alpha = 0.075f)
            var y = 0f
            while (y < size.height + step) {
                var x = 0f
                while (x < size.width + step) {
                    drawCircle(motif, radius = 13.dp.toPx(), center = androidx.compose.ui.geometry.Offset(x, y),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
                    drawLine(motif, androidx.compose.ui.geometry.Offset(x - 9.dp.toPx(), y - 9.dp.toPx()),
                        androidx.compose.ui.geometry.Offset(x + 9.dp.toPx(), y + 9.dp.toPx()), 1.dp.toPx())
                    drawLine(motif, androidx.compose.ui.geometry.Offset(x + 9.dp.toPx(), y - 9.dp.toPx()),
                        androidx.compose.ui.geometry.Offset(x - 9.dp.toPx(), y + 9.dp.toPx()), 1.dp.toPx())
                    x += step
                }
                y += step
            }
            // Faint mosque silhouette at the lower edge, blended into the parchment backdrop.
            val mosque = Color(0xFF28634C).copy(alpha = 0.055f)
            val centerX = size.width * 0.5f
            val baseY = size.height + 18.dp.toPx()
            drawRect(mosque, topLeft = androidx.compose.ui.geometry.Offset(centerX - 112.dp.toPx(), baseY - 94.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(224.dp.toPx(), 112.dp.toPx()))
            drawCircle(mosque, radius = 72.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(centerX, baseY - 94.dp.toPx()))
            drawRect(mosque, topLeft = androidx.compose.ui.geometry.Offset(centerX - 170.dp.toPx(), baseY - 148.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(25.dp.toPx(), 166.dp.toPx()))
            drawRect(mosque, topLeft = androidx.compose.ui.geometry.Offset(centerX + 145.dp.toPx(), baseY - 148.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(25.dp.toPx(), 166.dp.toPx()))
            drawCircle(mosque, radius = 13.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(centerX - 157.dp.toPx(), baseY - 151.dp.toPx()))
            drawCircle(mosque, radius = 13.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(centerX + 157.dp.toPx(), baseY - 151.dp.toPx()))
        }.padding(16.dp)
    ) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF153F33))
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("← رجوع", color = Color(0xFFF0D79D), fontWeight = FontWeight.Bold,
                    modifier = Modifier.tvRemoteFocus("ISLAM").clickable { player.pause(); onBack() }.padding(8.dp))
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text("۞  المركز الإسلامي  ۞", color = Color(0xFFF0D79D),
                        fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("القرآن الكريم • الصلاة • الذكر", color = Color(0xFFF5F0E4).copy(alpha = .9f),
                        fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            tabs.chunked(3).forEach { tabRow ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    tabRow.forEach { label ->
                        val selected = tab == label
                        Text(
                            label,
                            color = if (selected) Color(0xFFFFF9EB) else IslamGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                                .background(
                                    if (selected) Color(0xFF28634C) else Color(0xFFFDFBF5).copy(alpha = .92f),
                                    RoundedCornerShape(50)
                                )
                                .border(
                                    1.dp,
                                    if (selected) Color(0xFFD8B66E) else Color(0xFFB58A45).copy(alpha = .48f),
                                    RoundedCornerShape(50)
                                )
                                .tvRemoteFocus("ISLAM").clickable { tab = label; if (label == "رمضان") prayerLoading = true }
                                .padding(vertical = 11.dp, horizontal = 4.dp)
                        )
                    }
                    repeat(3 - tabRow.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        when (tab) {
            "المصحف" -> {
                var surahSearch by remember { mutableStateOf("") }
                var fontSize by remember { mutableIntStateOf(27) }
                var showSurahPicker by remember { mutableStateOf(false) }
                val readerPrefs = remember {
                    context.getSharedPreferences("lili8k_quran_reader", android.content.Context.MODE_PRIVATE)
                }
                val savedSurah = readerPrefs.getInt("saved_surah", 1)
                val currentSurah = surahs.firstOrNull { it.number == selectedSurah }
                val filteredSurahs = surahs.filter {
                    surahSearch.isBlank() ||
                        it.name.contains(surahSearch.trim(), ignoreCase = true) ||
                        it.englishName.contains(surahSearch.trim(), ignoreCase = true) ||
                        it.number.toString() == surahSearch.trim()
                }
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(
                        Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF173F32))
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text("۞  الْقُرْآنُ الْكَرِيمُ  ۞", color = Color(0xFFE2C27C),
                                fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text("مصحفك للقراءة والتدبّر", color = Color(0xFFF6EEDC), fontSize = 12.sp)
                            Text(currentSurah?.name ?: "اختر السورة", color = Color.White,
                                fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text(currentSurah?.let { "السورة \u0024{it.number}  •  \u0024{it.verses} آية" } ?: "114 سورة",
                                color = Color(0xFFE2C27C), fontSize = 11.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { showSurahPicker = true }, modifier = Modifier.weight(1f).tvRemoteFocus("ISLAM"),
                            shape = RoundedCornerShape(13.dp)) { Text("☷  فهرس السور", maxLines = 1) }
                        OutlinedButton( modifier = Modifier.tvRemoteFocus("ISLAM"),onClick = {
                            selectedSurah = savedSurah.coerceIn(1, 114)
                            player.pause(); playing = false
                        }, shape = RoundedCornerShape(13.dp)) { Text("↶ آخر موضع") }
                    }
                    if (showSurahPicker) {
                        AlertDialog(
                            onDismissRequest = { showSurahPicker = false; surahSearch = "" },
                            title = { Text("فهرس القرآن الكريم", color = IslamGreen, fontWeight = FontWeight.Bold) },
                            text = {
                                Column {
                                    OutlinedTextField(value = surahSearch, onValueChange = { surahSearch = it },
                                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                                        label = { Text("ابحث باسم السورة أو رقمها") })
                                    Spacer(Modifier.height(8.dp))
                                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                                        items(filteredSurahs, key = { it.number }) { s ->
                                            Text(
                                                "\u0024{s.number}.  \u0024{s.name}     •     \u0024{s.verses} آية",
                                                color = if (s.number == selectedSurah) IslamGold else IslamInk,
                                                fontWeight = if (s.number == selectedSurah) FontWeight.Bold else FontWeight.Medium,
                                                modifier = Modifier.fillMaxWidth().tvRemoteFocus("ISLAM").clickable {
                                                    player.pause(); playing = false
                                                    selectedSurah = s.number
                                                    showSurahPicker = false; surahSearch = ""
                                                    readerPrefs.edit().putInt("last_surah", s.number).apply()
                                                }.padding(vertical = 10.dp, horizontal = 5.dp)
                                            )
                                            Divider(color = IslamGold.copy(alpha = .22f))
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton( modifier = Modifier.tvRemoteFocus("ISLAM"),onClick = { showSurahPicker = false; surahSearch = "" }) {
                                    Text("إغلاق", color = IslamGreen)
                                }
                            },
                            containerColor = IslamBg
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        TextButton( modifier = Modifier.tvRemoteFocus("ISLAM"),enabled = selectedSurah > 1,
                            onClick = { selectedSurah--; player.pause(); playing = false }) {
                            Text("السورة السابقة", color = IslamGreen)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton( modifier = Modifier.tvRemoteFocus("ISLAM"),onClick = { fontSize = (fontSize - 2).coerceAtLeast(20) }) {
                                Text("A−", color = IslamGreen, fontWeight = FontWeight.Bold)
                            }
                            TextButton( modifier = Modifier.tvRemoteFocus("ISLAM"),onClick = { fontSize = (fontSize + 2).coerceAtMost(38) }) {
                                Text("A+", color = IslamGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                        TextButton( modifier = Modifier.tvRemoteFocus("ISLAM"),enabled = selectedSurah < 114,
                            onClick = { selectedSurah++; player.pause(); playing = false }) {
                            Text("السورة التالية", color = IslamGreen)
                        }
                    }
                    if (loading) {
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = IslamGreen)
                        }
                    } else if (error != null) {
                        Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            Text(error.orEmpty(), color = Color(0xFF9D382F), textAlign = TextAlign.Center)
                            Button( modifier = Modifier.tvRemoteFocus("ISLAM"),onClick = { selectedSurah = selectedSurah },
                                colors = ButtonDefaults.buttonColors(containerColor = IslamGreen)) {
                                Text("إعادة المحاولة")
                            }
                        }
                    } else {
                        Card(Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF3))) {
                            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("۞  بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ  ۞", color = IslamGold,
                                    fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp))
                                Divider(color = IslamGold.copy(alpha = .55f), thickness = 1.dp)
                                LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(vertical = 12.dp)) {
                                    item {
                                        Text(
                                            ayahs.joinToString("  ") { ayah -> "\u0024{ayah.text}  ۞\u0024{ayah.number}۞" },
                                            color = Color(0xFF26382F), fontSize = fontSize.sp,
                                            lineHeight = (fontSize * 1.95f).sp, textAlign = TextAlign.Justify,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                Divider(color = IslamGold.copy(alpha = .55f), thickness = 1.dp)
                                Text("۞  صدق الله العظيم  ۞", color = IslamGold, fontSize = 13.sp,
                                    modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            readerPrefs.edit().putInt("saved_surah", selectedSurah)
                                .putInt("last_surah", selectedSurah).apply()
                        }, modifier = Modifier.weight(1f).tvRemoteFocus("ISLAM"),
                            colors = ButtonDefaults.buttonColors(containerColor = IslamGreen),
                            shape = RoundedCornerShape(13.dp)) { Text("☆  حفظ موضع القراءة") }
                        OutlinedButton(onClick = {
                            if (playing && player.isPlaying) { player.pause(); playing = false }
                            else { playSelectedSurah() }
                        }, modifier = Modifier.weight(1f).tvRemoteFocus("ISLAM"), shape = RoundedCornerShape(13.dp)) {
                            Text(if (playing && player.isPlaying) "إيقاف التلاوة" else "▶ استمع للسورة")
                        }
                    }
                }
            }
            "الاستماع" -> {
                Spacer(Modifier.height(14.dp))
                Text("استمع إلى تلاوة السورة كاملة", color = IslamInk, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    "القارئ: ${reciters[reciterIndex].second}  ·  اضغط لتغيير القارئ",
                    color = IslamGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.tvRemoteFocus("ISLAM").clickable {
                        player.pause()
                        reciterIndex = (reciterIndex + 1) % reciters.size
                        playing = false
                    }.padding(vertical = 8.dp)
                )
                Spacer(Modifier.height(12.dp))
                Box {
                    Button( modifier = Modifier.tvRemoteFocus("ISLAM"),onClick = { menuExpanded = true }, colors = ButtonDefaults.buttonColors(containerColor = IslamGreen)) {
                        Text(surahs.firstOrNull { it.number == selectedSurah }?.name ?: "اختر السورة")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        surahs.forEach { s ->
                            DropdownMenuItem( modifier = Modifier.tvRemoteFocus("ISLAM"),text = { Text("${s.number}. ${s.name}") },
                                onClick = { selectedSurah = s.number; menuExpanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button( modifier = Modifier.tvRemoteFocus("ISLAM"),onClick = {
                    if (playing && player.isPlaying) player.pause()
                    else playSelectedSurah()
                }, colors = ButtonDefaults.buttonColors(containerColor = IslamGreen)) {
                    Text(when {
                        audioBuffering -> "جارٍ تحميل التلاوة..."
                        playing -> "إيقاف مؤقت"
                        else -> "▶ تشغيل التلاوة"
                    })
                }
                playbackError?.let {
                    Text(it, color = Color(0xFFB3261E), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text("يمكن اختيار أي سورة من القائمة. يحتاج الاستماع إلى اتصال بالإنترنت.",
                    color = IslamInk.copy(alpha = .7f), fontSize = 13.sp)
            }
            "الصلاة" -> {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text("مواقيت الصلاة ومنبّه الأذان", color = IslamInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = city, onValueChange = {
                            city = it
                            context.getSharedPreferences("lili8k_prayer_preferences", android.content.Context.MODE_PRIVATE)
                                .edit().putString("city", it).apply()
                        }, label = { Text("المدينة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button( modifier = Modifier.tvRemoteFocus("ISLAM"),
                            onClick = { prayerLoading = true; prayerError = null },
                            colors = ButtonDefaults.buttonColors(containerColor = IslamGreen)
                        ) { Text("تحديث المواقيت") }
                        LaunchedEffect(prayerLoading) {
                            if (prayerLoading) {
                                try {
                                    val loaded = withContext(Dispatchers.IO) { loadPrayerTimes(city.trim()) }
                                    prayerTimes = loaded
                                    context.getSharedPreferences("lili8k_prayer_preferences", android.content.Context.MODE_PRIVATE)
                                        .edit().putString("city", city.trim()).apply()
                                    PrayerAlarmRefreshWorker.schedule(context)
                                    loaded.forEach { item ->
                                        val alarm = PrayerAlarmScheduler.prayers.firstOrNull { it.name == item.name }
                                        if (alarm != null && prayerAlarmEnabled[alarm.id] == true) {
                                            PrayerAlarmScheduler.setPrayer(context, alarm, item.time, true)
                                        }
                                    }
                                } catch (e: Exception) {
                                    prayerError = "تعذر جلب المواقيت. تحقق من اسم المدينة والإنترنت."
                                } finally {
                                    prayerLoading = false
                                }
                            }
                        }
                        if (prayerLoading) CircularProgressIndicator(color = IslamGreen)
                        prayerError?.let { Text(it, color = Color(0xFF9D382F)) }
                        Text("منبّه الأذان", color = IslamGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("فعّل الأذان لكل صلاة على حدة. الفجر له تسجيل خاص، وبقية الصلوات لها تسجيلاتها.",
                            color = IslamInk.copy(alpha = .75f), fontSize = 12.sp)
                    }
                    items(prayerTimes.filter { it.name != "الشروق" }) { p ->
                        val alarm = PrayerAlarmScheduler.prayers.firstOrNull { it.name == p.name }
                        Card(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = .92f))
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(p.name, color = IslamGreen, fontWeight = FontWeight.Bold)
                                    Text(p.time, color = IslamInk, fontWeight = FontWeight.Bold)
                                }
                                if (alarm != null) {
                                    Switch( modifier = Modifier.tvRemoteFocus("ISLAM"),
                                        checked = prayerAlarmEnabled[alarm.id] == true,
                                        onCheckedChange = { enabled ->
                                            prayerAlarmEnabled = prayerAlarmEnabled + (alarm.id to enabled)
                                            PrayerAlarmScheduler.setPrayer(context, alarm, p.time, enabled)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button( modifier = Modifier.tvRemoteFocus("ISLAM"),
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        runCatching {
                                            context.startActivity(Intent(
                                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                Uri.parse("package:${context.packageName}")
                                            ))
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = IslamGreen)
                            ) { Text("ضبط دقة المنبّه") }
                            OutlinedButton( modifier = Modifier.tvRemoteFocus("ISLAM"),
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                                    }
                                }
                            ) { Text("إعدادات الإشعارات") }
                        }
                        Button( modifier = Modifier.tvRemoteFocus("ISLAM"),
                            onClick = {
                                val test = Intent(context, AdhanPlaybackService::class.java).apply {
                                    action = PrayerAlarmScheduler.ACTION_PLAY
                                    putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, "تجربة الأذان")
                                    putExtra(PrayerAlarmScheduler.EXTRA_AUDIO_URL, PrayerAlarmScheduler.prayers.first().audioUrl)
                                }
                                runCatching {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(test)
                                    else context.startService(test)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = IslamGold)
                        ) { Text("تجربة أذان الفجر") }
                        Text("عند تغيير المدينة، حدّث المواقيت ثم تأكد من تفعيل منبّه كل صلاة تريدها. يحتاج تشغيل الأذان إلى الإنترنت.",
                            color = IslamInk.copy(alpha = .72f), fontSize = 12.sp)
                        Text("قد تختلف الحسابات عن توقيت المسجد المحلي؛ اعتمد توقيت الجهة الدينية الرسمية في منطقتك عند الاختلاف.",
                            color = IslamInk.copy(alpha = .7f), fontSize = 12.sp)
                    }
                }
            }
            "رمضان" -> {
                val imsak = prayerTimes.firstOrNull { it.name.contains("الفجر") }?.time ?: "—"
                val iftar = prayerTimes.firstOrNull { it.name.contains("المغرب") }?.time ?: "—"
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF173F32))) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("🌙 رمضان كريم", color = Color(0xFFF0D79D), fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                                Text("برنامجك اليومي للصيام والعبادة", color = Color.White, fontSize = 13.sp)
                                Text("المدينة: $city", color = Color(0xFFE8D6AE), fontSize = 12.sp)
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF3))) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("الإمساك • الفجر", color = IslamGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(imsak, color = IslamInk, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF3))) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("الإفطار • المغرب", color = IslamGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(iftar, color = IslamInk, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(value = city, onValueChange = { city = it; prayerLoading = true },
                            label = { Text("المدينة لحساب المواقيت") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button( modifier = Modifier.tvRemoteFocus("ISLAM"),onClick = {
                            prayerLoading = true
                            prayerError = null
                        }, enabled = !prayerLoading, colors = ButtonDefaults.buttonColors(containerColor = IslamGreen)) {
                            Text(if (prayerLoading) "جارٍ التحديث..." else "تحديث مواقيت رمضان")
                        }
                        if (prayerLoading) CircularProgressIndicator(color = IslamGreen)
                        prayerError?.let { Text(it, color = Color(0xFF9D382F), fontSize = 12.sp) }
                        Text("قد تختلف المواقيت حسب طريقة الحساب والجهة الرسمية في منطقتك؛ اعتمد توقيت المسجد المحلي عند الاختلاف.",
                            color = IslamInk.copy(alpha = .7f), fontSize = 11.sp)
                    }
                    item {
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF3))) {
                            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("خطة يوم رمضاني", color = IslamGreen, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text("""• السحور مع تأخير السحور إلى ما قبل الفجر.
• المحافظة على الصلوات في أوقاتها.
• ورد يومي من القرآن الكريم، ويمكن فتح المصحف أو الاستماع من الأقسام أعلاه.
• الإكثار من الذكر والدعاء والصدقة.
• الإفطار عند دخول المغرب، ثم صلاة المغرب.""", color = IslamInk, fontSize = 14.sp, lineHeight = 25.sp)
                            }
                        }
                    }
                    item {
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFE8EFE7))) {
                            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("دعاء الصائم", color = IslamGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("اللَّهُمَّ إِنِّي أَسْأَلُكَ رَحْمَتَكَ وَمَغْفِرَتَكَ، وَأَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ.", color = IslamInk, fontSize = 17.sp, lineHeight = 31.sp, textAlign = TextAlign.End)
                                Text("اللَّهُمَّ تَقَبَّلْ صِيَامَنَا وَقِيَامَنَا وَاغْفِرْ لَنَا.", color = IslamInk, fontSize = 17.sp, lineHeight = 31.sp, textAlign = TextAlign.End)
                            }
                        }
                    }
                    item {
                        Text("محتوى رمضان", color = IslamGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("تلاوة القرآن • أذكار الصباح والمساء • دعاء الإفطار • قيام الليل • زكاة الفطر • ليلة القدر",
                            color = IslamInk.copy(alpha = .8f), fontSize = 13.sp, lineHeight = 24.sp)
                    }
                }
            }
            "الدعاء والرقية" -> {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("أدعية من القرآن والسنة", color = IslamGreen, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "اللَّهُمَّ رَبَّ النَّاسِ، أَذْهِبِ الْبَأْسَ، وَاشْفِ أَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا.",
                            color = IslamInk, fontSize = 19.sp, lineHeight = 34.sp,
                            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                        Text(
                            "رَبِّي إِنِّي مَسَّنِيَ الضُّرُّ وَأَنْتَ أَرْحَمُ الرَّاحِمِينَ",
                            color = IslamInk, fontSize = 19.sp, lineHeight = 34.sp,
                            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                        Text(
                            "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
                            color = IslamInk, fontSize = 19.sp, lineHeight = 34.sp,
                            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                        Text(
                            "أَسْأَلُ اللَّهَ الْعَظِيمَ رَبَّ الْعَرْشِ الْعَظِيمِ أَنْ يَشْفِيَكَ.",
                            color = IslamInk, fontSize = 19.sp, lineHeight = 34.sp,
                            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                        Text("أدعية البيت والتحصين", color = IslamGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "عند دخول البيت: التسمية وذكر الله والسلام على أهله. وعند الخروج: بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.",
                            color = IslamInk, fontSize = 17.sp, lineHeight = 31.sp,
                            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)
                        )
                        Text(
                            "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
                            color = IslamInk, fontSize = 19.sp, lineHeight = 34.sp,
                            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)
                        )
                        Text(
                            "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
                            color = IslamInk, fontSize = 18.sp, lineHeight = 32.sp,
                            textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp)
                        )
                        Text("أدعية مشهورة ومسموعة", color = IslamGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "مجموعة صوتية للأدعية، دعاء القنوت، دعاء ختم القرآن، أدعية الأنبياء وأدعية لعدد من القراء.",
                            color = IslamInk.copy(alpha = .75f), fontSize = 13.sp
                        )
                        Text(
                            "فتح مكتبة الأدعية الصوتية",
                            color = IslamGreen, fontWeight = FontWeight.Bold,
                            modifier = Modifier.tvRemoteFocus("ISLAM").clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ourquraan.com/audios/")))
                                }
                            }.padding(vertical = 8.dp)
                        )
                        Text(
                            "مصادر الأذكار وأدعية البيت والتحصين",
                            color = IslamGreen, fontWeight = FontWeight.Bold,
                            modifier = Modifier.tvRemoteFocus("ISLAM").clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sh.mta.sa/adhkar/home")))
                                }
                            }.padding(vertical = 8.dp)
                        )
                        Text("تلاوات الرقية الشرعية والأدعية الصوتية", color = IslamGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "اختر القسم ثم التسجيل. يظهر لك وضع التحميل أو التشغيل، وإذا تعذّر الصوت تظهر رسالة واضحة بدل زر لا يستجيب.",
                            color = IslamInk.copy(alpha = .72f), fontSize = 12.sp
                        )
                        playbackError?.let {
                            Text(it, color = Color(0xFFB3261E), fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
                        }
                    }
                    item {
                        Text("الرقية الشرعية", color = IslamGreen, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                        Text("تلاوات الرقية بأصوات القرّاء", color = IslamInk.copy(alpha = .7f), fontSize = 12.sp)
                    }
                    items(duaAudioTracks.filter { it.title.startsWith("آيات") }) { track ->
                        val index = duaAudioTracks.indexOf(track)
                        Card(
                            Modifier.fillMaxWidth().tvRemoteFocus("ISLAM").clickable {
                                playDuaTrack(track, index)
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedDuaAudio == index) Color(0xFFE4EFE7) else Color.White.copy(alpha = .94f)
                            )
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(track.title, color = IslamGreen, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(track.reader, color = IslamInk, fontSize = 13.sp)
                                Text(
                                    when {
                                        selectedDuaAudio == index && audioBuffering -> "جارٍ تحميل الصوت..."
                                        selectedDuaAudio == index && playing -> "يعمل الآن  ·  اضغط للإعادة"
                                        else -> "▶ تشغيل التسجيل"
                                    },
                                    color = IslamGold, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)
                                )
                                Text(
                                    "فتح صفحة المصدر والتوثيق",
                                    color = IslamGreen, fontSize = 11.sp,
                                    modifier = Modifier.tvRemoteFocus("ISLAM").clickable {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(track.sourceUrl)))
                                        }
                                    }.padding(top = 5.dp)
                                )
                            }
                        }
                    }
                    item {
                        Text("الدعاء والعلاج بالرقية", color = IslamGreen, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
                            modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
                        Text("تسجيلات مرتبة حسب الأشرطة", color = IslamInk.copy(alpha = .7f), fontSize = 12.sp)
                    }
                    items(duaAudioTracks.filter { !it.title.startsWith("آيات") }) { track ->
                        val index = duaAudioTracks.indexOf(track)
                        Card(
                            Modifier.fillMaxWidth().tvRemoteFocus("ISLAM").clickable { playDuaTrack(track, index) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedDuaAudio == index) Color(0xFFE4EFE7) else Color.White.copy(alpha = .94f)
                            )
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(track.title, color = IslamGreen, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(track.reader, color = IslamInk, fontSize = 13.sp)
                                Text(
                                    when {
                                        selectedDuaAudio == index && audioBuffering -> "جارٍ تحميل الصوت..."
                                        selectedDuaAudio == index && playing -> "يعمل الآن  ·  اضغط للإعادة"
                                        else -> "▶ تشغيل التسجيل"
                                    },
                                    color = IslamGold, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)
                                )
                                Text(
                                    "فتح صفحة المصدر والتوثيق",
                                    color = IslamGreen, fontSize = 11.sp,
                                    modifier = Modifier.tvRemoteFocus("ISLAM").clickable {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(track.sourceUrl))) }
                                    }.padding(top = 5.dp)
                                )
                            }
                        }
                    }
                    item {
                        Button( modifier = Modifier.tvRemoteFocus("ISLAM"),
                            onClick = { player.pause() },
                            colors = ButtonDefaults.buttonColors(containerColor = IslamGreen)
                        ) { Text("إيقاف مؤقت") }
                    }
                }
            }
            "الأذكار" -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(verifiedAzkar) { item ->
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = .92f))) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text(item.first, color = IslamGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(Modifier.height(6.dp))
                                Text(item.second, color = IslamInk, fontSize = 19.sp, lineHeight = 34.sp,
                                    textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
            else -> {
                Text("كتب ومراجع إسلامية", color = IslamInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("روابط لقراءة الكتب من مصادر إسلامية. يلزم اتصال بالإنترنت لفتحها.",
                    color = IslamInk.copy(alpha = .75f), fontSize = 13.sp)
                listOf(
                    "حصن المسلم" to "https://islamhouse.com/ar/books/2522/",
                    "مكتبة الكتب الإسلامية" to "https://waqfeya.net/",
                    "القرآن الكريم – النص والتلاوات" to "https://alquran.cloud/"
                ).forEach { book ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)
                        .tvRemoteFocus("ISLAM").clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(book.second))) } },
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = .92f))) {
                        Text(book.first, color = IslamGreen, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(16.dp))
                    }
                }
            }
        }
    }
}

private val duaAudioTracks = listOf(
    DuaAudioTrack(
        "آيات الرقية الشرعية",
        "ناصر القطامي",
        "https://d1.islamhouse.com/data/ar/ih_sounds/single_3/ar_Roqyah_Shar3eyah.mp3",
        "https://islamhouse.com/ar/audios/545011/"
    ),
    DuaAudioTrack(
        "آيات الرقية الشرعية",
        "فارس عباد",
        "https://d1.islamhouse.com/data/ar/ih_sounds/single/ar_Alroqyah_Faris_Abbad.mp3",
        "https://islamhouse.com/ar/audios/335289/"
    ),
    DuaAudioTrack(
        "آيات الرقية الشرعية",
        "أحمد العجمي",
        "https://d1.islamhouse.com/data/ar/ih_sounds/single/ar_Alroqyah_al3gmy.mp3",
        "https://islamhouse.com/ar/audios/151559/"
    ),
    DuaAudioTrack(
        "آيات الرقية الشرعية",
        "مشاري العفاسي",
        "https://d1.islamhouse.com/data/ar/ih_sounds/single/ar_Alroqyah_mshary.mp3",
        "https://islamhouse.com/ar/audios/151560/"
    ),
    DuaAudioTrack(
        "آيات الرقية الشرعية",
        "سعد الغامدي",
        "https://d1.islamhouse.com/data/ar/ih_sounds/single/ar_Alroqyah_alqamdy.mp3",
        "https://islamhouse.com/ar/audios/151561/"
    ),
    DuaAudioTrack(
        "آيات الرقية الشرعية",
        "ياسر الدوسري",
        "https://d1.islamhouse.com/data/ar/ih_sounds/single/ar_Alroqyah_dosry.mp3",
        "https://islamhouse.com/ar/audios/151569/"
    ),
    DuaAudioTrack(
        "قراءة الدعاء والعلاج بالرقى — الشريط الأول",
        "سعيد بن وهف القحطاني وسليمان الشويهي",
        "https://d1.islamhouse.com/data/ar/ih_sounds/chain/Reading_Book_of_Treatment_by_the_Ruqya/ar_Treatment_by_the_Ruqya_Shuwaihi/ar_01_Treatment_by_the_Ruqya_Shuwaihi.mp3",
        "https://islamhouse.com/ar/audios/325925/"
    ),
    DuaAudioTrack(
        "قراءة الدعاء والعلاج بالرقى — الشريط الثاني",
        "سعيد بن وهف القحطاني وسليمان الشويهي",
        "https://d1.islamhouse.com/data/ar/ih_sounds/chain/Reading_Book_of_Treatment_by_the_Ruqya/ar_Treatment_by_the_Ruqya_Shuwaihi/ar_02_Treatment_by_the_Ruqya_Shuwaihi.mp3",
        "https://islamhouse.com/ar/audios/325925/"
    ),
    DuaAudioTrack(
        "قراءة الدعاء والعلاج بالرقى — الشريط الثالث",
        "سعيد بن وهف القحطاني وسليمان الشويهي",
        "https://d1.islamhouse.com/data/ar/ih_sounds/chain/Reading_Book_of_Treatment_by_the_Ruqya/ar_Treatment_by_the_Ruqya_Shuwaihi/ar_03_Treatment_by_the_Ruqya_Shuwaihi.mp3",
        "https://islamhouse.com/ar/audios/325925/"
    ),
    DuaAudioTrack(
        "قراءة الدعاء والعلاج بالرقى — الشريط الرابع",
        "سعيد بن وهف القحطاني وسليمان الشويهي",
        "https://d1.islamhouse.com/data/ar/ih_sounds/chain/Reading_Book_of_Treatment_by_the_Ruqya/ar_Treatment_by_the_Ruqya_Shuwaihi/ar_04_Treatment_by_the_Ruqya_Shuwaihi.mp3",
        "https://islamhouse.com/ar/audios/325925/"
    )
)

private val verifiedAzkar = listOf(
    "آية الكرسي" to "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
    "سورة الإخلاص" to "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ",
    "سورة الفلق" to "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
    "سورة الناس" to "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ",
    "ذكر" to "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ"
)

private fun loadSurahIndex(): List<QuranSurah> {
    val json = getJson("https://api.alquran.cloud/v1/surah").getJSONArray("data")
    return (0 until json.length()).map { i ->
        val item = json.getJSONObject(i)
        QuranSurah(item.getInt("number"), item.getString("name"),
            item.getString("englishName"), item.getInt("numberOfAyahs"))
    }
}

private fun loadSurahAyahs(number: Int): List<QuranAyah> {
    val json = getJson("https://api.alquran.cloud/v1/surah/$number/quran-uthmani")
        .getJSONObject("data").getJSONArray("ayahs")
    return (0 until json.length()).map { i ->
        val item = json.getJSONObject(i)
        QuranAyah(item.getInt("numberInSurah"), item.getString("text"))
    }
}

internal fun loadPrayerTimes(city: String): List<PrayerTime> {
    require(city.isNotBlank()) { "City is required" }
    val encodedCity = URLEncoder.encode(city, "UTF-8")
    val date = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
    val root = getJson("https://api.aladhan.com/v1/timingsByCity/$date?city=$encodedCity&country=Algeria&method=19")
    val timings = root.getJSONObject("data").getJSONObject("timings")
    return listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha").map { key ->
        PrayerTime(when (key) {
            "Fajr" -> "الفجر"; "Sunrise" -> "الشروق"; "Dhuhr" -> "الظهر"
            "Asr" -> "العصر"; "Maghrib" -> "المغرب"; else -> "العشاء"
        }, timings.getString(key).take(5))
    }
}

private fun getJson(address: String): JSONObject {
    val connection = (URL(address).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15000
        readTimeout = 20000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "LILI8K/0.4.0")
    }
    try {
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        check(code in 200..299) { "HTTP $code" }
        return JSONObject(body)
    } finally {
        connection.disconnect()
    }
}
