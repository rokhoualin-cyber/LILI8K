package com.lili8k.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

private data class CinemaPick(val channel: M3uChannel, val score: Int, val reason: String)

private val CinemaBg = Color(0xFF080F1C)
private val CinemaGold = Color(0xFFE7C477)
private val CinemaText = Color(0xFFF3F5F8)

private val cinemaMoods = linkedMapOf(
    "أكشن" to listOf("action", "أكشن", "قتال", "حرب", "مغامرة"),
    "كوميديا" to listOf("comedy", "كوميديا", "ضحك", "كوميدي"),
    "دراما" to listOf("drama", "دراما", "رومانسي", "رومانسية"),
    "خيال علمي" to listOf("sci-fi", "science fiction", "خيال علمي", "فضاء"),
    "عربي" to listOf("arab", "arabic", "عربي", "مصري", "سوري", "لبناني", "جزائري"),
    "جزائري" to listOf("alger", "dz", "جزائري", "الجزائر"),
    "عائلي" to listOf("family", "kids", "children", "عائلي", "أطفال", "كرتون")
)

@Composable
fun AiCinemaScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember(context) { ExoPlayer.Builder(context).build() }
    var mood by remember { mutableStateOf("عربي") }
    var query by remember { mutableStateOf("") }
    var picks by remember { mutableStateOf<List<CinemaPick>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("اقتراحات ذكية من الأفلام والمسلسلات الموجودة في اشتراكاتك.") }
    var playing by remember { mutableStateOf<M3uChannel?>(null) }

    DisposableEffect(player) { onDispose { player.release() } }
    BackHandler {
        if (playing != null) { player.stop(); playing = null } else onBack()
    }

    fun recommend() {
        scope.launch {
            loading = true
            status = "جارٍ تحليل مكتبتك واختيار المحتوى المناسب..."
            try {
                val result = withContext(Dispatchers.IO) {
                    val sources = allBrowserSubscriptions(context)
                    val catalog = sources.flatMap { source ->
                        listOf("FILMS", "SERIES").flatMap { section ->
                            runCatching { loadChannelsForSource(source, section) }.getOrDefault(emptyList())
                        }
                    }.distinctBy { browserChannelIdentity(it) }
                    val adultBlocked = context.getSharedPreferences("lili8k_parental", android.content.Context.MODE_PRIVATE)
                        .getBoolean("adult_block", false)
                    val safeCatalog = filterAdultContent(catalog, adultBlocked)
                    val favArray = JSONArray(context.getSharedPreferences("lili8k_favorites", android.content.Context.MODE_PRIVATE)
                        .getString("urls", "[]") ?: "[]")
                    val favoriteKeys = (0 until favArray.length()).map { favArray.optString(it) }.toSet()
                    val historyPrefs = context.getSharedPreferences("lili8k_playback_history", android.content.Context.MODE_PRIVATE)
                    val terms = cinemaMoods[mood].orEmpty()
                    safeCatalog.mapNotNull { channel ->
                        val searchable = (channel.name + " " + channel.group).lowercase()
                        val moodScore = terms.count { searchable.contains(it.lowercase()) } * 5
                        val queryScore = if (query.isBlank()) 0 else if (searchable.contains(query.trim().lowercase())) 12 else 0
                        val favoriteScore = if (favoriteKey(channel.streamUrl) in favoriteKeys) 8 else 0
                        val watchedScore = if (historyPrefs.getLong(playbackPositionStorageKey(channel.streamUrl), -1L) >= 0L) 4 else 0
                        val score = moodScore + queryScore + favoriteScore + watchedScore
                        if (score > 0 || (query.isBlank() && terms.isEmpty())) {
                            CinemaPick(channel, score, when {
                                favoriteScore > 0 -> "من مفضلاتك"
                                watchedScore > 0 -> "تابعت محتوى مشابهًا سابقًا"
                                queryScore > 0 -> "يطابق بحثك"
                                moodScore > 0 -> "يناسب مزاجك: $mood"
                                else -> "من مكتبتك"
                            })
                        } else null
                    }.sortedWith(compareByDescending<CinemaPick> { it.score }.thenBy { it.channel.name.lowercase() }).take(100)
                }
                picks = result
                status = if (result.isEmpty()) "لم نجد محتوى مطابقًا في اشتراكاتك. جرّب تصنيفًا آخر أو أضف اشتراكًا يحتوي على هذا النوع."
                    else "وجدنا ${result.size} اقتراحًا من مكتبتك. الترتيب يعتمد على التصنيف والبحث والمفضلة."
            } catch (e: Exception) {
                picks = emptyList()
                status = "تعذّر تحليل المكتبة. تحقق من الاشتراكات والإنترنت."
            } finally { loading = false }
        }
    }

    LaunchedEffect(Unit) { recommend() }

    Column(Modifier.fillMaxSize().background(CinemaBg).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("‹ رجوع", color = CinemaGold, fontWeight = FontWeight.Bold,
                modifier = Modifier.tvRemoteFocus("AI CINEMA").clickable { if (playing != null) { player.stop(); playing = null } else onBack() }.padding(8.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text("AI CINEMA", color = CinemaGold, fontSize = 23.sp, fontWeight = FontWeight.Black)
                Text("اختيارات ذكية من مكتبتك", color = CinemaText.copy(alpha = .65f), fontSize = 11.sp)
            }
        }
        if (playing != null) {
            Text(playing!!.name, color = CinemaText, fontWeight = FontWeight.Bold)
            AndroidView(factory = { PlayerView(it).apply { this.player = player; useController = true } },
                modifier = Modifier.fillMaxWidth().weight(1f))
            Button( modifier = Modifier.tvRemoteFocus("AI CINEMA"),onClick = { player.stop(); playing = null }, colors = ButtonDefaults.buttonColors(containerColor = CinemaGold)) {
                Text("إغلاق المشغّل", color = CinemaBg)
            }
        } else {
            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(cinemaMoods.keys.toList()) { item ->
                    val active = mood == item
                    Text(item, color = if (active) CinemaBg else CinemaText,
                        modifier = Modifier.background(if (active) CinemaGold else Color(0xFF17263B), RoundedCornerShape(18.dp))
                            .tvRemoteFocus("AI CINEMA").clickable { mood = item; recommend() }.padding(horizontal = 11.dp, vertical = 9.dp),
                        fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.weight(1f),
                    singleLine = true, label = { Text("كلمة أو اسم فيلم") })
                Button( modifier = Modifier.tvRemoteFocus("AI CINEMA"),onClick = { recommend() }, enabled = !loading,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaGold)) { Text("اقتراح", color = CinemaBg) }
            }
            Text(status, color = CinemaText.copy(alpha = .7f), fontSize = 11.sp)
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = CinemaGold)
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(picks, key = { browserChannelIdentity(it.channel) }) { pick ->
                    var focused by remember { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.tvRemoteFocus("AI CINEMA").focusable()
                        .tvRemoteFocus("AI CINEMA").clickable {
                            val stream = pick.channel.streamUrl
                            if (stream.startsWith("http", true)) {
                                playing = pick.channel
                                player.setMediaItem(MediaItem.fromUri(stream))
                                player.prepare()
                                player.play()
                            } else {
                                status = "هذا المحتوى يحتاج إلى محلّل الاشتراك الخاص به؛ افتحه من قسم الأفلام أو المسلسلات."
                            }
                        }
                        .background(if (focused) Color(0xFF263C59) else Color(0xFF14243A), RoundedCornerShape(12.dp))
                        .border(if (focused) 2.dp else 1.dp, if (focused) CinemaGold else Color.White.copy(alpha = .1f), RoundedCornerShape(12.dp))
                        .padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(pick.channel.name, color = CinemaText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(pick.channel.group, color = CinemaText.copy(alpha = .6f), fontSize = 10.sp)
                            Text(pick.reason, color = CinemaGold, fontSize = 10.sp)
                        }
                        Text("▶", color = CinemaGold, fontSize = 18.sp)
                    }
                }
            }
        }
    }
}
